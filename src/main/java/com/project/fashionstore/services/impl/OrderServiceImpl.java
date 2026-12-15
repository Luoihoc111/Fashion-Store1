package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.*;
import com.project.fashionstore.entity.*;
import com.project.fashionstore.enums.OrderStatus;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.*;
import com.project.fashionstore.responses.*;
import com.project.fashionstore.services.CouponService;
import com.project.fashionstore.services.OrderService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.enums.TransactionStatus;
import com.project.fashionstore.repositories.PaymentTransactionRepository;
import org.springframework.data.domain.PageImpl;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final PaymentMethodsRepository paymentMethodsRepository;
    private final ModelMapper modelMapper;
    private final SizeProductRepository sizeProductRepository;
    private final CouponRepository couponRepository;
    private final CouponService couponService;
    private final LocalizationUtils localizationUtils;
    private final PaymentTransactionRepository paymentTransactionRepository;

    private void configureModelMapper() {
        if (modelMapper.getTypeMap(OrderDTO.class, Order.class) == null) {
            modelMapper.createTypeMap(OrderDTO.class, Order.class)
                    .addMappings(mapper -> {
                        // Cố tình skip không cho copy id, totalMoney, trackingNumber từ DTO
                        // — tránh việc người dùng sửa JSON gửi lên totalMoney = 1000đ
                        mapper.skip(Order::setId);
                        mapper.skip(Order::setTotalMoney);
                        mapper.skip(Order::setTrackingNumber);
                    });
        }
    }

    @Override
    @Transactional
    // Neu ma thao tac DB ben duoi bi loi Spring co the tu rollbach dc
    public OrderResponse createOrder(OrderDTO dto) throws Exception {
        if (dto.getUserId() == null) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("order.error.user_id_required"));
        }
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("user.error.not_found", dto.getUserId())));

        PaymentMethod paymentMethod = paymentMethodsRepository.findById(dto.getPaymentMethodId())
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("payment.method.not_found")));

        Order order = new Order();

        configureModelMapper();
        modelMapper.map(dto, order);
        // copy tự động họ tên, SĐT, địa chỉ, ghi chú từ OrderDTO sang Order

        order.setUser(user);
        order.setPaymentMethod(paymentMethod);
        // tu gan cung ngay dat
        order.setOrderDate(LocalDate.now());
        order.setStatus(OrderStatus.PENDING);
        order.setActive(true);
        order.setPaymentStatus(PaymentStatus.UNPAID);

        List<CartItemDTO> cartItems = dto.getCartItems();
        // Kiem tra gio hang rong, SP ton tai, dung size va du ton kho (goi validateAndResolveCartItems() o OrderServiceImpl.java dong 531)
        validateAndResolveCartItems(cartItems);

        List<String> couponCodes = dto.getCouponCodes();
        if ((couponCodes == null || couponCodes.isEmpty())
                && dto.getCouponCode() != null && !dto.getCouponCode().isBlank()) {
            couponCodes = Collections.singletonList(dto.getCouponCode());
        }
        // Goi ham calculateCouponValue() o CouponServiceImpl.java (dong 403) de tinh gia & ma giam gia phia server
        OrderCalculationResponse calculationResult = couponService.calculateCouponValue(
                couponCodes,
                dto.getCartItems());

        order.setTotalMoney(calculationResult.getTotalMoney());

        if (calculationResult.getCouponCode() != null) {
            Coupon coupon = couponRepository.findByCode(calculationResult.getCouponCode()).orElse(null);
            order.setCoupon(coupon);
            if (coupon != null) {
                // Tang so luot da dung voucher toan don (goi markCouponUsed() o CouponServiceImpl.java dong 543)
                couponService.markCouponUsed(coupon);
            }
        }

        Order savedOrder = orderRepository.save(order);

        List<OrderDetail> orderDetails = new ArrayList<>();

        for (int i = 0; i < cartItems.size(); i++) {
            CartItemDTO item = cartItems.get(i);
            OrderDetailResponse detailRes = calculationResult.getOrderDetails().get(i);

            Product product = productRepository.findById(item.getProductId()).get();
            SizeProduct sizeProduct = sizeProductRepository.findById(item.getSizeId()).get();

            OrderDetail detail = new OrderDetail();
            detail.setOrder(savedOrder);
            detail.setProduct(product);
            detail.setSizeProduct(sizeProduct);
            detail.setNumberOfProducts(item.getQuantity());

            detail.setPrice(detailRes.getPrice());
            detail.setTotalMoney(detailRes.getTotalMoney());
            detail.setCost(product.getCost());
            detail.setTotalcost((product.getCost() == null ? 0 : product.getCost()) * item.getQuantity());

            if (detailRes.getCouponCode() != null) {
                Coupon detailCoupon = couponRepository.findByCode(detailRes.getCouponCode()).orElse(null);
                detail.setCoupon(detailCoupon);
                if (detailCoupon != null) {
                    // Tang so luot da dung voucher cua san pham (goi markCouponUsed() o CouponServiceImpl.java dong 543)
                    couponService.markCouponUsed(detailCoupon);
                }
            }

            orderDetails.add(detail);

            // Tru ton kho thuc te theo dung size trong DB
            sizeProductRepository.decreaseStock(
                    item.getQuantity(),
                    sizeProduct.getId());
        }

        orderDetailRepository.saveAll(orderDetails);
        savedOrder.setOrderDetails(orderDetails);

        return OrderResponse.fromOrder(savedOrder);
    }

    @Override
    public OrderResponse getOrder(Long id, User requester) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found")));
        if (!isAdminUser(requester) &&
                !order.getUser().getId().equals(requester.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED, localizationUtils.getMessage("auth.error.unauthorized"));
        }
        return OrderResponse.fromOrder(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrder(Long id, OrderDTO dto, User requester) throws Exception {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found ")));

        User orderOwner = order.getUser();
        boolean isAdmin = isAdminUser(requester);

        if (!isAdmin) {
            if (!orderOwner.getId().equals(requester.getId())) {
                throw new AppException(ErrorCode.UNAUTHORIZED, localizationUtils.getMessage("auth.error.unauthorized"));
            }
            if (order.getStatus() != OrderStatus.PENDING) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("order.error.update_status_invalid"));
            }
            dto.setUserId(requester.getId());
        }

        if (dto.getPaymentMethodId() != null) {
            if (order.getPaymentMethod() == null
                    || !dto.getPaymentMethodId().equals(order.getPaymentMethod().getId())) {
                PaymentMethod paymentMethod = paymentMethodsRepository.findById(dto.getPaymentMethodId())
                        .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                                localizationUtils.getMessage("payment.method.not_found")));
                order.setPaymentMethod(paymentMethod);
            }
        }

        if (dto.getFullName() != null && !dto.getFullName().trim().isEmpty())
            order.setFullName(dto.getFullName().trim());
        if (dto.getPhoneNumber() != null && !dto.getPhoneNumber().trim().isEmpty())
            order.setPhoneNumber(dto.getPhoneNumber().trim());
        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty())
            order.setEmail(dto.getEmail().trim());
        if (dto.getAddress() != null && !dto.getAddress().trim().isEmpty())
            order.setAddress(dto.getAddress().trim());
        if (dto.getNote() != null)
            order.setNote(dto.getNote().trim());

        if (isAdmin && dto.getUserId() != null && !dto.getUserId().equals(orderOwner.getId())) {
            User newOwner = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("user.error.not_found", dto.getFullName())));
            order.setUser(newOwner);
        } else {
            order.setUser(orderOwner);
        }

        if (order.getStatus() == OrderStatus.PENDING && dto.getCartItems() != null && !dto.getCartItems().isEmpty()) {
            updateOrderDetails(order, dto);
        }

        Order updatedOrder = orderRepository.save(order);
        log.info("Order {} updated successfully by user {}", id, requester.getId());

        return OrderResponse.fromOrder(updatedOrder);
    }

    private void updateOrderDetails(Order order, OrderDTO dto) {
        List<CartItemDTO> newCartItems = dto.getCartItems();
        List<OrderDetail> oldDetails = order.getOrderDetails();
        if (oldDetails != null) {
            for (OrderDetail oldDetail : oldDetails) {
                if (oldDetail.getSizeProduct() != null) {
                    sizeProductRepository.increaseStock(oldDetail.getNumberOfProducts(),
                            oldDetail.getSizeProduct().getId());
                }
            }
            orderDetailRepository.deleteAll(oldDetails);
            order.getOrderDetails().clear();
        }

        validateAndResolveCartItems(newCartItems);

        List<String> couponCodes = dto.getCouponCodes();
        OrderCalculationResponse calculationResult = couponService.calculateCouponValue(
                couponCodes,
                newCartItems);

        order.setTotalMoney(calculationResult.getTotalMoney());

        if (calculationResult.getCouponCode() != null) {
            Coupon coupon = couponRepository.findByCode(calculationResult.getCouponCode()).orElse(null);
            order.setCoupon(coupon);
        } else {
            order.setCoupon(null);
        }

        List<OrderDetail> newDetails = new ArrayList<>();

        for (int i = 0; i < newCartItems.size(); i++) {
            CartItemDTO item = newCartItems.get(i);
            OrderDetailResponse detailRes = calculationResult.getOrderDetails().get(i);

            Product product = productRepository.findById(item.getProductId()).get();
            SizeProduct sizeProduct = sizeProductRepository.findById(item.getSizeId()).get();

            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(product);
            detail.setSizeProduct(sizeProduct);
            detail.setNumberOfProducts(item.getQuantity());

            detail.setPrice(detailRes.getPrice());
            detail.setTotalMoney(detailRes.getTotalMoney());
            detail.setCost(product.getCost());
            detail.setTotalcost((product.getCost() == null ? 0 : product.getCost()) * item.getQuantity());

            if (detailRes.getCouponCode() != null) {
                Coupon detailCoupon = couponRepository.findByCode(detailRes.getCouponCode()).orElse(null);
                detail.setCoupon(detailCoupon);
                if (detailCoupon != null) {
                    couponService.markCouponUsed(detailCoupon);
                }
            }

            newDetails.add(detail);

            sizeProductRepository.decreaseStock(item.getQuantity(), sizeProduct.getId());
        }

        orderDetailRepository.saveAll(newDetails);
        order.setOrderDetails(newDetails);
    }

    @Override
    public Page<OrderResponse> getOrdersOfAdmin(String keyword, String status, Pageable pageable) {
        OrderStatus orderStatus = null;
        if (status != null && !status.isEmpty()) {
            try {
                orderStatus = OrderStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Invalid order status: {}", status);
            }
        }

        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty())
                ? keyword.trim()
                : null;

        Page<Order> orders = orderRepository.searchOrdersForAdmin(orderStatus, trimmedKeyword, pageable);
        List<OrderResponse> orderResponses = orders.getContent().stream()
                .map(this::enrichOrderWithPaymentInfo)
                .collect(Collectors.toList());

        return new PageImpl<>(orderResponses, pageable, orders.getTotalElements());
    }

    @Override
    public Page<OrderResponse> getOrdersOfUser(Long userId, String keyword, String status,
            Pageable pageable, User requester) {

        if (!isAdminUser(requester)
                && !requester.getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED,
                    localizationUtils.getMessage("auth.error.unauthorized"));
        }

        OrderStatus orderStatus = null;
        if (status != null && !status.isEmpty()) {
            try {
                orderStatus = OrderStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Invalid order status: {}", status);
            }
        }
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty())
                ? keyword.trim()
                : null;

        Page<Order> orders = orderRepository.searchOrdersForUser(userId, trimmedKeyword, orderStatus, pageable);
        return orders.map(OrderResponse::fromOrder);
    }

    @Override
    public List<OrderResponse> findByUserId(Long userId, User requester) {
        if (!isAdminUser(requester) && !requester.getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED, localizationUtils.getMessage("auth.error.unauthorized"));
        }
        List<Order> orders = orderRepository.findByUserId(userId);
        return orders.stream().map(OrderResponse::fromOrder).collect(Collectors.toList());
    }

    @Override
    public Page<OrderResponse> findByUserId(Long userId, PageRequest pageRequest) {
        Page<Order> orders = orderRepository.findByUserId(userId, pageRequest);
        return orders.map(OrderResponse::fromOrder);
    }

    @Override
    public List<PaymentMethod> getPaymentMethod() {
        return paymentMethodsRepository.findAll();
    }

    @Override
    public List<AnalysisRfmResponse> getRfmnData() {
        try {
            return transformRfmData(orderRepository.getRfmData());
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, "Failed to load RFM data");
        }
    }

    private List<AnalysisRfmResponse> transformRfmData(List<Map<String, Object>> rfmData) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        List<AnalysisRfmResponse> analysisRfmResponses = new ArrayList<>();
        for (Map<String, Object> data : rfmData) {
            Long userId = (Long) data.get("user_id");
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, "User not found"));
            AnalysisRfmResponse dto = new AnalysisRfmResponse();
            dto.setUserId(userId);
            dto.setUser(user);
            dto.setLastOrderDate(dateFormat.format((Date) data.get("last_order_date")));
            dto.setRecency((Long) data.get("recency"));
            dto.setFrequency((Long) data.get("frequency"));
            dto.setMonetary((Double) data.get("monetary"));
            dto.setFrequencyPercent((Double) data.get("frequency_percent"));
            dto.setMonetaryPercent((Double) data.get("monetary_percent"));
            dto.setRecencyRank((Integer) data.get("recency_rank"));
            dto.setFrequencyRank((Long) data.get("frequency_rank"));
            dto.setMonetaryRank((Long) data.get("monetary_rank"));
            dto.setRfmRank((String) data.get("rfm_rank"));
            dto.setRfmSegment((String) data.get("rfm_segment"));
            analysisRfmResponses.add(dto);
        }
        return analysisRfmResponses;
    }

    @Override
    public List<AnalysisRfmResponse> getRetentionData() {
        try {
            return transformDataRetention(orderRepository.getRetentionData());
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("analytics.rfm.failed"));
        }
    }

    private List<AnalysisRfmResponse> transformDataRetention(List<Map<String, Object>> retentionData) {
        List<AnalysisRfmResponse> results = new ArrayList<>();
        for (Map<String, Object> data : retentionData) {
            AnalysisRfmResponse response = new AnalysisRfmResponse();
            response.setFirstMonth((String) data.get("first_month"));
            response.setRetentionMonthNo((Long) data.get("month_no"));
            response.setNewUsers((Long) data.get("new_users"));
            response.setRetainedUsers((Long) data.get("retain_user"));
            String retentionRateStr = (String) data.get("retention_rate");
            Double rate = 0.0;
            try {
                if (retentionRateStr != null && retentionRateStr.endsWith("%"))
                    rate = Double.parseDouble(retentionRateStr.replace("%", ""));
                else if (retentionRateStr != null)
                    rate = Double.parseDouble(retentionRateStr);
            } catch (NumberFormatException e) {
                log.error("Invalid retention_rate", retentionRateStr);
            }
            response.setValue(rate);
            results.add(response);
        }
        return results;
    }

    @Override
    @Transactional
    // Admin doi trang thai don hang (PENDING -> PROCESSING -> SHIPPED -> DELIVERED hoac CANCELLED)
    public OrderResponse updateOrderStatus(Long orderId, String status, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found")));

        try {
            OrderStatus newStatus = OrderStatus.valueOf(status.toUpperCase());

            switch (newStatus) {
                case PENDING -> {
                    order.setStatus(OrderStatus.PENDING);
                    order.setShippingDate(null);
                }
                case PROCESSING -> {
                    order.setStatus(OrderStatus.PROCESSING);
                    order.setShippingDate(null);
                }
                case SHIPPED -> {
                    order.setStatus(OrderStatus.SHIPPED);
                    order.setShippingDate(LocalDate.now());
                }
                case DELIVERED, COMPLETED -> {
                    order.setStatus(OrderStatus.DELIVERED);
                    order.setActive(true);
                    // Neu la don COD thi khi giao thanh cong tu dong danh dau da thanh toan PAID
                    if (order.getPaymentMethod() != null
                            && "COD".equalsIgnoreCase(order.getPaymentMethod().getName())) {
                        order.setPaymentStatus(PaymentStatus.PAID);
                        order.setPaidAt(java.time.LocalDateTime.now());
                    }
                }
                case CANCELLED -> {
                    if (reason == null || reason.trim().isEmpty()) {
                        throw new AppException(ErrorCode.INVALID_ARGUMENT,
                                localizationUtils.getMessage("order.error.cancel_reason_required_status"));
                    }
                    // Huy don va hoan lai ton kho (goi performCancellation() o OrderServiceImpl.java dong 587)
                    performCancellation(order, reason);
                }
                default -> throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("order.error.status_required"));
            }

            Order savedOrder = orderRepository.save(order);
            return OrderResponse.fromOrder(savedOrder);

        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("order.error.invalid_status", status));
        }
    }

    @Override
    @Transactional
    // User hoac Admin huy don (User chi duoc huy don cua chinh minh)
    public void cancelOrder(Long id, String reason, User requester) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found")));

        if (!isAdminUser(requester) // Goi isAdminUser() o OrderServiceImpl.java dong 579
                && !order.getUser().getId().equals(requester.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED, localizationUtils.getMessage("auth.error.unauthorized"));
        }

        // Huy don va cong hoan lai ton kho (goi performCancellation() o OrderServiceImpl.java dong 587)
        performCancellation(order, reason);
        orderRepository.save(order);
    }

    @Override
    public Order getOrderEntity(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found")));

        boolean isAdmin = isAdminUser(user);
        if (!isAdmin && !order.getUser().getId().equals(user.getId())) {
            throw new AppException(
                    ErrorCode.UNAUTHORIZED,
                    localizationUtils.getMessage("auth.error.unauthorized"));
        }

        return order;
    }

    private void validateAndResolveCartItems(List<CartItemDTO> cartItems) {
        // Nem loi va dung toan bo ham Creeatr order
        if (cartItems == null || cartItems.isEmpty()) {
            throw new AppException(ErrorCode.CART_EMPTY, localizationUtils.getMessage("cart.error.empty"));
        }
        // duyet tung mon an moi item chua proedcut id sizeid quantityu
        for (CartItemDTO item : cartItems) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, //// ko tim thay nem loi
                            localizationUtils.getMessage("product.error.not_found", item.getProductId())));

            SizeProduct sizeProduct;
            // khach co chon size
            if (item.getSizeId() != null) {
                sizeProduct = sizeProductRepository.findById(item.getSizeId())
                        .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, // ko tim thay nem loi
                                localizationUtils.getMessage("size.error.not_found")));
            } else {
                // Lay toan bo danh sach size cua sp do tu db
                List<SizeProduct> productSizes = sizeProductRepository.findByProductId(product.getId());
                // loai bo nhung size da het hoac so luong nhieu hon trong gio hang
                sizeProduct = productSizes.stream()
                        .filter(sp -> sp.getTotal() != null && sp.getTotal() >= item.getQuantity())
                        .findFirst()
                        .orElseThrow(() -> {
                            // neu k con size nao phu hop
                            if (productSizes.isEmpty()) {
                                return new AppException(ErrorCode.DATA_NOT_FOUND,
                                        localizationUtils.getMessage("size.error.not_found"));
                            }
                            SizeProduct first = productSizes.get(0);
                            // het hang
                            return new AppException(ErrorCode.OUT_OF_STOCK,
                                    localizationUtils.getMessage("product.error.out_of_stock_detail",
                                            product.getName(), first.getSizeName()));
                        });
                item.setSizeId(sizeProduct.getId());
            }
            // Kiem tra size co thuoc sp nay ko
            // Ví dụ tránh trường hợp ai đó gửi productId của cái quần giá rẻ 100k
            // nhưng ghép nhầm sizeId của đôi giày, hoặc gửi sai ID
            if (!sizeProduct.getProduct().getId().equals(product.getId())) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("size.error.mismatch", product.getName()));
            }
            // kiem tra size con hang ko
            if (sizeProduct.getTotal() == null || sizeProduct.getTotal() < item.getQuantity()) {
                throw new AppException(ErrorCode.OUT_OF_STOCK,
                        localizationUtils.getMessage("product.error.out_of_stock_detail",
                                product.getName(), sizeProduct.getSizeName()));
            }
        }
    }

    private boolean isAdminUser(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return false;
        }
        String roleName = user.getRole().getName();
        return "ADMIN".equalsIgnoreCase(roleName) || "ROLE_ADMIN".equalsIgnoreCase(roleName);
    }

    private void performCancellation(Order order, String reason) {
        if (OrderStatus.SHIPPED.equals(order.getStatus())
                || OrderStatus.DELIVERED.equals(order.getStatus())
                || OrderStatus.COMPLETED.equals(order.getStatus())) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("order.error.cannot_cancel_shipped"));
        }

        if (OrderStatus.CANCELLED.equals(order.getStatus())) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("order.error.already_cancelled"));
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setActive(false);
        order.setCancellationReason(reason);

        for (OrderDetail detail : order.getOrderDetails()) {
            if (detail.getSizeProduct() != null) {
                sizeProductRepository.increaseStock(
                        detail.getNumberOfProducts(),
                        detail.getSizeProduct().getId());
            }
        }
    }

    private OrderResponse enrichOrderWithPaymentInfo(Order order) {
        OrderResponse response = OrderResponse.fromOrder(order);

        List<PaymentTransaction> transactions = paymentTransactionRepository
                .findByOrderIdOrderByCreatedAtDesc(order.getId());

        boolean hasSuccessfulTransaction = transactions.stream()
                .anyMatch(t -> t.getStatus() == TransactionStatus.SUCCESS);

        response.setHasSuccessfulTransaction(hasSuccessfulTransaction);

        if (hasSuccessfulTransaction) {
            PaymentTransaction successTransaction = transactions.stream()
                    .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                    .findFirst()
                    .orElse(null);

            if (successTransaction != null) {
                response.setPaymentGateway(successTransaction.getGatewayType().name());
                response.setTransactionId(successTransaction.getGatewayTransactionId());

                if (order.getPaidAt() == null && successTransaction.getPaidAt() != null) {
                    response.setPaidAt(successTransaction.getPaidAt());
                }
            }
        }

        return response;
    }
}
