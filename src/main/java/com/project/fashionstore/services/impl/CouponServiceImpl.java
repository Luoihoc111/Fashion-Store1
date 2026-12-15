package com.project.fashionstore.services.impl;

import com.project.fashionstore.components.SecurityUtils;
import com.project.fashionstore.dtos.CartItemDTO;
import com.project.fashionstore.dtos.CouponDTO;
import com.project.fashionstore.dtos.CouponItemDTO;
import com.project.fashionstore.dtos.GrantCouponDTO;
import com.project.fashionstore.entity.Coupon;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.CouponRepository;
import com.project.fashionstore.repositories.ProductRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.CouponAvailableResponse;
import com.project.fashionstore.responses.CouponResponse;
import com.project.fashionstore.responses.OrderCalculationResponse;
import com.project.fashionstore.responses.OrderDetailResponse;
import com.project.fashionstore.services.CouponService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@Slf4j
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final LocalizationUtils localizationUtils;
    private final ExpressionParser parser = new SpelExpressionParser();

    @Override
    @Transactional
    // Admin tao 1 ma giam gia moi (ho tro toan don hoac 1 SP cu the, kem han dung & gioi han luot)
    public CouponResponse createCoupon(CouponDTO dto) {
        String code = dto.getCode().trim().toUpperCase();
        if (couponRepository.findByCode(code).isPresent()) {
            throw new AppException(
                    ErrorCode.COUPON_DUPLICATE,
                    localizationUtils.getMessage("coupon.error.duplicate"));
        }

        validateDateRange(dto.getStartsAt(), dto.getExpiresAt()); // Goi validateDateRange() dong 608

        boolean applyToAll = Boolean.TRUE.equals(dto.getApplyToAll());
        // Neu ap cho 1 san pham (applyToAll = false) thi khong can muc gia toi thieu (dat = 0)
        Double minOrderValue = (applyToAll && dto.getMinOrderValue() != null)
                ? Math.max(dto.getMinOrderValue(), 0.0)
                : 0.0;
        String attribute = dto.getAttribute();
        String operator = dto.getOperator();
        String value = dto.getValue();

        if ((attribute == null || attribute.isBlank()) && minOrderValue > 0) {
            attribute = "amount";
            operator = ">=";
            value = String.valueOf(Math.round(minOrderValue));
        } else if (!applyToAll && (attribute == null || attribute.isBlank())) {
            attribute = null;
            operator = null;
            value = null;
        } else {
            validateCouponCondition(attribute, operator, value);
        }

        User assignedUser = null;
        if (dto.getAssignedUserId() != null && dto.getAssignedUserId() > 0) {
            assignedUser = userRepository.findById(dto.getAssignedUserId())
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("user.error.not_found", dto.getAssignedUserId())));
        }

        Product product = null;
        if (!applyToAll) {
            if (dto.getProductId() == null) {
                throw new AppException(
                        ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("coupon.error.require_product"));
            }
            product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("product.error.not_found")));
        }

        Coupon coupon = Coupon.builder()
                .code(code)
                .name(dto.getName().trim())
                .active(dto.getActive() != null ? dto.getActive() : true)
                .attribute(attribute)
                .operator(operator)
                .value(value)
                .discountAmount(dto.getDiscountAmount())
                .isPercent(dto.getIsPercent())
                .applyToAll(applyToAll)
                .product(product)
                .assignedUser(assignedUser)
                .minOrderValue(minOrderValue)
                .maxDiscountAmount(dto.getMaxDiscountAmount())
                .startsAt(dto.getStartsAt())
                .expiresAt(dto.getExpiresAt())
                .usageLimit(dto.getUsageLimit())
                .usedCount(0)
                .build();

        Coupon saved = couponRepository.save(coupon);
        return CouponResponse.fromCoupon(saved);
    }

    @Override
    @Transactional
    // Admin cap phat hang loat ma giam gia ca nhan cho danh sach user da chon (moi user 1 ma rieng)
    public List<CouponResponse> grantCouponToUsers(GrantCouponDTO dto) {
        validateDateRange(dto.getStartsAt(), dto.getExpiresAt());

        boolean applyToAll = dto.getApplyToAll() == null || Boolean.TRUE.equals(dto.getApplyToAll());
        Product product = null;
        if (!applyToAll) {
            if (dto.getProductId() == null) {
                throw new AppException(
                        ErrorCode.INVALID_ARGUMENT,
                        localizationUtils.getMessage("coupon.error.require_product"));
            }
            product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("product.error.not_found")));
        }

        double minOrderValue = (applyToAll && dto.getMinOrderValue() != null)
                ? Math.max(dto.getMinOrderValue(), 0.0)
                : 0.0;
        String attribute = minOrderValue > 0 ? "amount" : null;
        String operator = minOrderValue > 0 ? ">=" : null;
        String value = minOrderValue > 0 ? String.valueOf(Math.round(minOrderValue)) : null;

        String prefix = (dto.getCodePrefix() != null && !dto.getCodePrefix().isBlank())
                ? dto.getCodePrefix().trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "")
                : "GIFT";
        int usageLimit = (dto.getUsageLimit() != null && dto.getUsageLimit() > 0) ? dto.getUsageLimit() : 1;

        List<CouponResponse> created = new ArrayList<>();
        Set<Long> uniqueUserIds = new LinkedHashSet<>(dto.getUserIds());

        for (Long userId : uniqueUserIds) {
            User targetUser = userRepository.findById(userId)
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("user.error.not_found", userId)));

            String randomSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String code = prefix + "-" + userId + "-" + randomSuffix;

            Coupon coupon = Coupon.builder()
                    .code(code)
                    .name(dto.getName().trim())
                    .active(true)
                    .attribute(attribute)
                    .operator(operator)
                    .value(value)
                    .discountAmount(dto.getDiscountAmount())
                    .isPercent(dto.getIsPercent())
                    .applyToAll(applyToAll)
                    .product(product)
                    .assignedUser(targetUser)
                    .minOrderValue(minOrderValue)
                    .maxDiscountAmount(dto.getMaxDiscountAmount())
                    .startsAt(dto.getStartsAt())
                    .expiresAt(dto.getExpiresAt())
                    .usageLimit(usageLimit)
                    .usedCount(0)
                    .build();

            created.add(CouponResponse.fromCoupon(couponRepository.save(coupon)));
        }

        return created;
    }

    @Override
    @Transactional
    public CouponResponse updateCoupon(Long id, CouponDTO dto) {
        Coupon existingCoupon = getCouponById(id);

        if (dto.getCode() != null && !dto.getCode().isBlank()) {
            String newCode = dto.getCode().trim().toUpperCase();
            if (!existingCoupon.getCode().equalsIgnoreCase(newCode) &&
                    couponRepository.findByCode(newCode).isPresent()) {
                throw new AppException(
                        ErrorCode.COUPON_DUPLICATE,
                        localizationUtils.getMessage("coupon.error.duplicate"));
            }
            existingCoupon.setCode(newCode);
        }

        if (dto.getName() != null)
            existingCoupon.setName(dto.getName().trim());
        if (dto.getActive() != null)
            existingCoupon.setActive(dto.getActive());

        LocalDateTime nextStartsAt = dto.getStartsAt() != null ? dto.getStartsAt() : existingCoupon.getStartsAt();
        LocalDateTime nextExpiresAt = dto.getExpiresAt() != null ? dto.getExpiresAt() : existingCoupon.getExpiresAt();
        validateDateRange(nextStartsAt, nextExpiresAt);
        existingCoupon.setStartsAt(dto.getStartsAt());
        existingCoupon.setExpiresAt(dto.getExpiresAt());

        if (dto.getApplyToAll() != null)
            existingCoupon.setApplyToAll(dto.getApplyToAll());

        boolean nextApplyToAll = Boolean.TRUE.equals(existingCoupon.getApplyToAll());
        if (!nextApplyToAll) {
            existingCoupon.setMinOrderValue(0.0);
            if ("amount".equals(existingCoupon.getAttribute())) {
                existingCoupon.setAttribute(null);
                existingCoupon.setOperator(null);
                existingCoupon.setValue(null);
            }
        } else if (dto.getMinOrderValue() != null) {
            double minOrderVal = Math.max(dto.getMinOrderValue(), 0.0);
            existingCoupon.setMinOrderValue(minOrderVal);
            if ((dto.getAttribute() == null || dto.getAttribute().isBlank()) && minOrderVal > 0) {
                existingCoupon.setAttribute("amount");
                existingCoupon.setOperator(">=");
                existingCoupon.setValue(String.valueOf(Math.round(minOrderVal)));
            } else if (minOrderVal == 0 && "amount".equals(existingCoupon.getAttribute())) {
                existingCoupon.setAttribute(null);
                existingCoupon.setOperator(null);
                existingCoupon.setValue(null);
            }
        }

        if (dto.getAttribute() != null)
            existingCoupon.setAttribute(dto.getAttribute());
        if (dto.getOperator() != null)
            existingCoupon.setOperator(dto.getOperator());
        if (dto.getValue() != null)
            existingCoupon.setValue(dto.getValue());

        if (dto.getDiscountAmount() != null)
            existingCoupon.setDiscountAmount(dto.getDiscountAmount());
        if (dto.getIsPercent() != null)
            existingCoupon.setIsPercent(dto.getIsPercent());
        existingCoupon.setMaxDiscountAmount(dto.getMaxDiscountAmount());
        existingCoupon.setUsageLimit(dto.getUsageLimit());

        validateCouponCondition(
                existingCoupon.getAttribute(),
                existingCoupon.getOperator(),
                existingCoupon.getValue());

        if (Boolean.TRUE.equals(existingCoupon.getApplyToAll())) {
            existingCoupon.setProduct(null);
        } else if (dto.getProductId() != null) {
            Product product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("product.error.not_found")));
            existingCoupon.setProduct(product);
        }

        if (dto.getAssignedUserId() != null) {
            if (dto.getAssignedUserId() <= 0) {
                existingCoupon.setAssignedUser(null);
            } else {
                User assignedUser = userRepository.findById(dto.getAssignedUserId())
                        .orElseThrow(() -> new AppException(
                                ErrorCode.DATA_NOT_FOUND,
                                localizationUtils.getMessage("user.error.not_found", dto.getAssignedUserId())));
                existingCoupon.setAssignedUser(assignedUser);
            }
        }

        Coupon saved = couponRepository.save(existingCoupon);

        Coupon refreshed = couponRepository.findById(saved.getId())
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("coupon.error.not_found")));

        return CouponResponse.fromCoupon(refreshed);
    }

    @Override
    public Coupon getCouponById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new AppException(
                        ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("coupon.error.not_found")));
    }

    @Override
    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = getCouponById(id);

        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    // Loc danh sach voucher thanh 2 nhom (valid: dung duoc ngay, invalid: kem ly do vi sao chua du dk) de FE hien thi luc chon voucher
    public CouponAvailableResponse getApplicableCoupons(List<CartItemDTO> cartItems) {
        List<CouponItemDTO> validList = new ArrayList<>();
        List<CouponItemDTO> invalidList = new ArrayList<>();

        if (cartItems == null || cartItems.isEmpty()) {
            return CouponAvailableResponse.builder()
                    .valid(validList)
                    .invalid(invalidList)
                    .build();
        }

        double totalAmount = 0;
        int totalQty = 0;
        Map<Long, Double> lineAmount = new HashMap<>();
        Map<Long, Integer> lineQty = new HashMap<>();

        for (CartItemDTO item : cartItems) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product == null)
                continue;

            double sellingPrice = (product.getOriginalPrice() != null)
                    ? product.getOriginalPrice()
                    : product.getPrice();
            double amount = sellingPrice * item.getQuantity();
            int qty = item.getQuantity();

            totalAmount += amount;
            totalQty += qty;

            lineAmount.merge(product.getId(), amount, Double::sum);
            lineQty.merge(product.getId(), qty, Integer::sum);
        }

        User currentUser = securityUtils.getLoggedInUser();
        Long currentUserId = currentUser != null ? currentUser.getId() : null;
        List<Coupon> candidateCoupons = couponRepository.findActiveAvailableForUser(currentUserId);
        LocalDateTime now = LocalDateTime.now();

        for (Coupon coupon : candidateCoupons) {
            if (!coupon.isWithinValidityWindow(now)) {
                String timeReason = (coupon.getStartsAt() != null && now.isBefore(coupon.getStartsAt()))
                        ? "Phiếu chưa tới thời gian áp dụng"
                        : "Phiếu giảm giá đã hết hạn";
                invalidList.add(buildCouponItem(coupon, timeReason));
                continue;
            }
            if (!coupon.hasRemainingUsage()) {
                invalidList.add(buildCouponItem(coupon, "Phiếu giảm giá đã hết lượt sử dụng"));
                continue;
            }

            boolean eligible = false;

            if (Boolean.TRUE.equals(coupon.getApplyToAll())) {
                eligible = isCouponConditionMet(coupon, totalAmount, totalQty);
            } else if (coupon.getProduct() != null) {
                Long targetProdId = coupon.getProduct().getId();
                if (lineAmount.containsKey(targetProdId)) {
                    eligible = isCouponConditionMet(
                            coupon,
                            lineAmount.get(targetProdId),
                            lineQty.get(targetProdId));
                }
            }

            if (eligible) {
                validList.add(buildCouponItem(coupon, null));
            } else {
                String reason = buildReason(coupon, totalAmount, totalQty);
                invalidList.add(buildCouponItem(coupon, reason));
            }
        }

        return CouponAvailableResponse.builder()
                .valid(validList)
                .invalid(invalidList)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderCalculationResponse calculateCouponValue(List<String> couponCodes, List<CartItemDTO> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("cart.error.empty"));
        }

        User currentUser = securityUtils.getLoggedInUser();
        LocalDateTime now = LocalDateTime.now();

        List<Coupon> inputCoupons = new ArrayList<>();
        if (couponCodes != null && !couponCodes.isEmpty()) {
            Set<String> uniqueCodes = couponCodes.stream()
                    .filter(c -> c != null && !c.isBlank())
                    .map(String::trim)
                    .collect(Collectors.toSet());
            // tra tung ma trong db mot ma chi dc giua lai vao input coupons neu qua du 4dk
            for (String code : uniqueCodes) {
                couponRepository.findByCode(code).ifPresent(c -> {
                    if (c.isActive()// dang bat
                            && c.isWithinValidityWindow(now)// con han
                            && c.hasRemainingUsage()// com luot
                            && c.isAccessibleByUser(currentUser))// mã dùng chung, hoặc đúng là mã được cấp cho user
                                                                 // đang đăng nhập.
                    {
                        inputCoupons.add(c);
                    }
                });
            }
        }

        double rawTotal = 0;
        double totalProductDiscount = 0;
        double eligibleTotalForGlobal = 0;
        List<OrderDetailResponse> details = new ArrayList<>();
        

        for (CartItemDTO cart : cartItems) {
            Product product = productRepository.findById(cart.getProductId())
                    .orElseThrow(() -> new AppException(
                            ErrorCode.DATA_NOT_FOUND,
                            localizationUtils.getMessage("product.error.not_found")));
            //orignal price gia sau sale neu co ko co thi lay price
            double sellingPrice = (product.getOriginalPrice() != null)
                    ? product.getOriginalPrice()
                    : product.getPrice();

            int quantity = cart.getQuantity();
            //Nhan so luong r cong toong
            double lineRaw = sellingPrice * quantity;
            rawTotal += lineRaw;

            Coupon appliedLineCoupon = null;
            //tim trong inputcoupon co ma nao ap dung rieng cho tung sp k
            for (Coupon c : inputCoupons) {
                if (!Boolean.TRUE.equals(c.getApplyToAll()) // false
                        && c.getProduct() != null
                        && c.getProduct().getId().equals(product.getId())) { // trung id
                    if (isCouponConditionMet(c, lineRaw, quantity)) {
                        appliedLineCoupon = c;
                        break;
                    }
                }
            }
            // VD ao polo 500k lineRaw=500k ap rung 1 ma rieng la 20% => line discount = 100k tien con lai la = 400k
            // qyan short lineraw = 300k line discount = 0d
            // raw total = 500+300 = 800
            // totelProductDiscount = 100
            // eligibleTotalForGlobal = 400 + 300 = 700k

            double lineDiscount = 0;
            if (appliedLineCoupon != null) {
                lineDiscount = calculateDiscount(appliedLineCoupon, lineRaw);//tinh tien rieng mon dc ap dung rieng coupon
                totalProductDiscount += lineDiscount;
            }
            eligibleTotalForGlobal += (lineRaw - lineDiscount);//để lát nữa áp tiếp mã toàn đơn (tránh tính giảm chồng 2 lần trên phần đã giảm)

            details.add(OrderDetailResponse.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .price(sellingPrice)
                    .numberOfProducts(quantity)
                    .totalMoney(Math.max(lineRaw - lineDiscount, 0))
                    .couponCode(appliedLineCoupon != null ? appliedLineCoupon.getCode() : null)
                    .couponDiscount(lineDiscount > 0 ? lineDiscount : null)
                    .build());
        }

    double globalDiscount = 0;
    String appliedGlobalCode = null;

    List<Coupon> globalCandidates = inputCoupons.stream()
                .filter(c -> Boolean.TRUE.equals(c.getApplyToAll()))
                .toList();
    // Gia su raw total = 500+400=900
    // totalProductdiscount = 50k
    // eligibleTotal = 500+(400-50) = 850k
    // vd inputcoupon co 4 ma (1.quan; 2 va 3 ap dung toan bo nma co dk , 4 k co dk)
    // chay qua getapplytoALl loai ma 1 con lai 3
    // sum dem so tong so luong (danh cho voucher yeu cau so luong)

    if(!globalCandidates.isEmpty())
    {
        int totalValidQuantity = cartItems.stream()
                .mapToInt(CartItemDTO::getQuantity)
                .sum();

        for (Coupon globalC : globalCandidates) {
            // Ham nay o dong 555-585
            if (isCouponConditionMet(globalC, eligibleTotalForGlobal, totalValidQuantity)) {
                // isCouponConditionMet(VIP100K, 850.000, 3)
                // so sanh amount< minOrderValue (850<1000) thi k du dkien
                // isCouponConditionMet(VIP50K, 850.000, 3)
                // du dk globalDiscount = 50k, appliedGlobalCode = VIP50K, break
                globalDiscount = calculateDiscount(globalC, eligibleTotalForGlobal);
                appliedGlobalCode = globalC.getCode();
                break;
            }
        }
    }
    // tinh tong tien cuoi cung

    double finalTotal = (rawTotal - totalProductDiscount) - globalDiscount;

    return OrderCalculationResponse.builder().subTotal(rawTotal).productDiscount(totalProductDiscount).globalDiscount(globalDiscount).couponCode(appliedGlobalCode).totalMoney(Math.max(finalTotal,0)).orderDetails(details).build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponResponse> getMyCoupons(User user) {
        if (user == null) {
            return Collections.emptyList();
        }
        LocalDateTime now = LocalDateTime.now();
        return couponRepository.findActiveAvailableForUser(user.getId()).stream()
                .filter(c -> c.isWithinValidityWindow(now) && c.hasRemainingUsage())
                .map(CouponResponse::fromCoupon)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    // Tang so luot da su dung (usedCount + 1) sau khi dat don thanh cong
    public void markCouponUsed(Coupon coupon) {
        if (coupon == null)
            return;
        int nextUsedCount = (coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1;
        coupon.setUsedCount(nextUsedCount);
        coupon.setUsedAt(LocalDateTime.now());
        if (coupon.getUsageLimit() != null && nextUsedCount >= coupon.getUsageLimit()) {
            coupon.setUsed(true);
        }
        couponRepository.save(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    // Tim kiem danh sach voucher cho trang Admin
    public Page<CouponResponse> getAllCoupons(String keyword, Boolean active, Pageable pageable) {

        Page<Coupon> couponPage = couponRepository.searchCoupons(keyword, active, pageable);

        return couponPage.map(CouponResponse::fromCoupon);
    }

    @Override
    // Kiem tra voucher co dat dieu kien (con han, con luot, du gia tri don toi thieu va bieu thuc SpEL) khong
    public boolean isCouponConditionMet(Coupon coupon, double amount, int quantity) {
        if (coupon == null || !coupon.isActive())
            return false;
        if (!coupon.isWithinValidityWindow(LocalDateTime.now()))
            return false;
        if (!coupon.hasRemainingUsage())
            return false;
        if (coupon.getMinOrderValue() != null && coupon.getMinOrderValue() > 0 && amount < coupon.getMinOrderValue()) {
            return false;
        }

        String attr = coupon.getAttribute();
        String op = coupon.getOperator();
        String val = coupon.getValue();

        if (attr == null || op == null || val == null || attr.isBlank())
            return true;

        if ("=".equals(op))
            op = "==";

        StandardEvaluationContext ctx = new StandardEvaluationContext();
        ctx.setVariable("amount", amount);
        ctx.setVariable("quantity", quantity);

        try {
            double numericValue = Double.parseDouble(val);
            String expressionStr = "#" + attr + " " + op + " " + numericValue;
            Expression exp = parser.parseExpression(expressionStr);
            Boolean rs = exp.getValue(ctx, Boolean.class);
            return Boolean.TRUE.equals(rs);
        } catch (Exception e) {
            log.error("Lỗi khi parse điều kiện coupon: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public double calculateDiscount(Coupon coupon, double amount) {
        if (coupon == null || amount <= 0)
            return 0;
        if (Boolean.TRUE.equals(coupon.getIsPercent())) {
            double discount = amount * (coupon.getDiscountAmount() / 100.0);
            if (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount() > 0) {
                discount = Math.min(discount, coupon.getMaxDiscountAmount());
            }
            return Math.min(discount, amount);
        }
        return Math.min(coupon.getDiscountAmount(), amount);
    }

    private void validateDateRange(LocalDateTime startsAt, LocalDateTime expiresAt) {
        if (startsAt != null && expiresAt != null && !expiresAt.isAfter(startsAt)) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    "Ngày hết hạn phải sau ngày bắt đầu áp dụng");
        }
    }

    private void validateCouponCondition(String attribute, String operator, String value) {
        if (attribute == null || attribute.isBlank()) {
            return;
        }
        List<String> validAttributes = Arrays.asList("amount", "quantity");
        if (!validAttributes.contains(attribute)) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("coupon.error.invalid_attribute"));
        }
        List<String> validOperators = Arrays.asList(">", ">=", "<", "<=", "==", "=");
        if (!validOperators.contains(operator)) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("coupon.error.invalid_operator"));
        }
        if (value == null || value.isBlank()) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("coupon.error.value_required"));
        }
        try {
            Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new AppException(
                    ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("coupon.error.value_numeric"));
        }
    }

    private CouponItemDTO buildCouponItem(Coupon coupon, String reasonKey) {
        String descKey = coupon.getIsPercent()
                ? "coupon.desc.percent"
                : "coupon.desc.amount";

        String description = localizationUtils.getMessage(descKey, coupon.getDiscountAmount());

        String couponType;
        String productName = null;
        String applicableScope;

        if (Boolean.TRUE.equals(coupon.getApplyToAll())) {
            couponType = localizationUtils.getMessage("coupon.type.global");
            applicableScope = localizationUtils.getMessage("coupon.scope.all_orders");
        } else {
            couponType = localizationUtils.getMessage("coupon.type.product");

            if (coupon.getProduct() != null) {
                productName = coupon.getProduct().getName();
                applicableScope = localizationUtils.getMessage("coupon.scope.product", productName);
            } else {
                applicableScope = localizationUtils.getMessage("coupon.scope.unknown");
            }
        }

        return CouponItemDTO.builder()
                .id(coupon.getId())
                .code(coupon.getCode())
                .name(coupon.getName())
                .discountAmount(coupon.getDiscountAmount())
                .isPercent(coupon.getIsPercent())
                .description(description)
                .reason(reasonKey)
                .applyToAll(coupon.getApplyToAll())
                .productId(coupon.getProduct() != null ? coupon.getProduct().getId() : null)
                .couponType(couponType)
                .productName(productName)
                .applicableScope(applicableScope)
                .minOrderValue(coupon.getMinOrderValue() != null ? coupon.getMinOrderValue() : 0.0)
                .maxDiscountAmount(coupon.getMaxDiscountAmount())
                .startsAt(coupon.getStartsAt())
                .expiresAt(coupon.getExpiresAt())
                .usageLimit(coupon.getUsageLimit())
                .usedCount(coupon.getUsedCount() != null ? coupon.getUsedCount() : 0)
                .assignedToUser(coupon.getAssignedUser() != null)
                .build();
    }

    private String buildReason(Coupon coupon, double amount, int quantity) {
        if (!Boolean.TRUE.equals(coupon.getApplyToAll()) && coupon.getProduct() != null) {
            return "Chỉ áp dụng cho sản phẩm: " + coupon.getProduct().getName();
        }
        if (coupon.getMinOrderValue() != null && coupon.getMinOrderValue() > 0 && amount < coupon.getMinOrderValue()) {
            return localizationUtils.getMessage("coupon.reason.min_amount", Math.round(coupon.getMinOrderValue()));
        }

        String attr = coupon.getAttribute();
        String val = coupon.getValue();

        if (attr == null || val == null || attr.isBlank()) {
            return localizationUtils.getMessage("coupon.reason.not_eligible");
        }

        if (attr.equals("amount")) {
            return localizationUtils.getMessage("coupon.reason.min_amount", val);
        }

        if (attr.equals("quantity")) {
            return localizationUtils.getMessage("coupon.reason.min_quantity", val);
        }

        return localizationUtils.getMessage("coupon.reason.not_eligible");
    }
}