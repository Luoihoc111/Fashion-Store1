package com.project.fashionstore.services.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.fashionstore.config.VnPayConfig;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.entity.PaymentMethod;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.*;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.PaymentTransactionRepository;
import com.project.fashionstore.repositories.OrderRepository;
import com.project.fashionstore.responses.VnPayIpnResponse;
import com.project.fashionstore.responses.VnPayPaymentResponse;
import com.project.fashionstore.responses.VnPayReturnResponse;
import com.project.fashionstore.services.PaymentService;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.utils.VnPayUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final OrderRepository orderRepository;
    private final LocalizationUtils localizationUtils;
    private final VnPayConfig vnPayConfig;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    // Tao giao dich thanh toan cho don hang (mac dinh bankCode = null, locale = "vn")
    public Object createPayment(Order order, GatewayType gatewayType) throws Exception {
        return createPayment(order, gatewayType, null, "vn"); // Goi createPayment() o PaymentServiceImpl.java (dong 56)
    }

    @Override
    @Transactional
    // Khoi tao giao dich thanh toan: kiem tra don hop le, huy giao dich PENDING cu, tao link VNPay
    public Object createPayment(Order order, GatewayType gatewayType, String bankCode, String locale) throws Exception {
        log.info("Creating payment for order {} with gateway {}", order.getId(), gatewayType);

        validateOrderForPayment(order); // Goi validateOrderForPayment() o PaymentServiceImpl.java (dong 157)
        cancelExistingPendingTransactions(order.getId()); // Goi cancelExistingPendingTransactions() dong 173

        if (gatewayType == GatewayType.VNPAY) {
            return createVnPayPayment(order, bankCode, locale); // Goi createVnPayPayment() o PaymentServiceImpl.java (dong 227)
        }

        throw new AppException(ErrorCode.PAYMENT_GATEWAY_NOT_SUPPORTED,
                "Cổng thanh toán " + gatewayType + " chưa được hỗ trợ");
    }

    @Override
    @Transactional
    // Xu ly khi trinh duyet khach quay ve tu VNPay (Return URL): kiem tra chu ky, so tien va cap nhat PAID
    public VnPayReturnResponse handleVnPayReturn(Map<String, String> params) {
        // Kiem tra chu ky HMAC-SHA512 tu VNPay gui ve (goi VnPayUtil.verifySignature() o VnPayUtil.java dong 111)
        if (!VnPayUtil.verifySignature(params, vnPayConfig.effectiveHashSecret())) {
            log.warn("VNPay return invalid signature for txnRef={}", params != null ? params.get("vnp_TxnRef") : null);
            throw new AppException(ErrorCode.PAYMENT_INVALID_SIGNATURE,
                    localizationUtils.getMessage("payment.vnpay.invalid_signature"));
        }

        String txnRef = params.get("vnp_TxnRef");
        PaymentTransaction transaction = paymentTransactionRepository.findByTransactionId(txnRef)
                .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_TRANSACTION_NOT_FOUND,
                        localizationUtils.getMessage("payment.transaction.not_found")));

        // Doi chieu so tien nhan duoc voi so tien cua don hang trong DB (goi isAmountMatching() dong 381)
        if (!isAmountMatching(params.get("vnp_Amount"), transaction.getAmount())) {
            throw new AppException(ErrorCode.PAYMENT_CALLBACK_FAILED,
                    localizationUtils.getMessage("payment.vnpay.invalid_amount"));
        }

        // Neu giao dich van dang PENDING thi cap nhat ket qua va doi Order -> PAID (goi applyVnPayCallbackResult() dong 330)
        if (transaction.getStatus() == TransactionStatus.PENDING) {
            applyVnPayCallbackResult(transaction, params);
        }

        Order order = transaction.getOrder();
        String responseCode = params.getOrDefault("vnp_ResponseCode", transaction.getResponseCode());

        return VnPayReturnResponse.builder()
                .orderId(order.getId())
                .transactionId(transaction.getTransactionId())
                .gatewayTransactionId(transaction.getGatewayTransactionId())
                .bankCode(params.get("vnp_BankCode"))
                .bankTranNo(params.get("vnp_BankTranNo"))
                .cardType(params.get("vnp_CardType"))
                .amount(transaction.getAmount())
                .responseCode(responseCode)
                .transactionStatus(transaction.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .message(transaction.getResponseMessage())
                .payDate(params.get("vnp_PayDate"))
                .paidAt(transaction.getPaidAt())
                .build();
    }

    @Override
    @Transactional
    // Xu ly Webhook IPN (server VNPay tu goi ngam sang server minh de chot giao dich)
    public VnPayIpnResponse handleVnPayIpn(Map<String, String> params) {
        try {
            // Kiem tra chu ky (goi VnPayUtil.verifySignature() o VnPayUtil.java dong 111)
            if (!VnPayUtil.verifySignature(params, vnPayConfig.effectiveHashSecret())) {
                log.warn("VNPay IPN invalid signature for txnRef={}", params != null ? params.get("vnp_TxnRef") : null);
                return VnPayIpnResponse.of("97", "Invalid Signature");
            }

            String txnRef = params.get("vnp_TxnRef");
            if (txnRef == null || txnRef.isBlank()) {
                return VnPayIpnResponse.of("01", "Order not found");
            }

            PaymentTransaction transaction = paymentTransactionRepository.findByTransactionId(txnRef)
                    .orElse(null);
            if (transaction == null) {
                log.warn("VNPay IPN transaction not found: {}", txnRef);
                return VnPayIpnResponse.of("01", "Order not found");
            }

            // Kiem tra khop so tien (goi isAmountMatching() o PaymentServiceImpl.java dong 381)
            if (!isAmountMatching(params.get("vnp_Amount"), transaction.getAmount())) {
                log.warn("VNPay IPN amount mismatch for txnRef={}: received={}, expected={}",
                        txnRef, params.get("vnp_Amount"), transaction.getAmount() * 100);
                return VnPayIpnResponse.of("04", "Invalid Amount");
            }

            // Neu don da xu ly truoc do roi thi bao da xac nhan (tranh cong tien/luu trung 2 lan)
            if (transaction.getStatus() != TransactionStatus.PENDING) {
                log.info("VNPay IPN transaction {} already confirmed with status {}", txnRef, transaction.getStatus());
                return VnPayIpnResponse.of("02", "Order already confirmed");
            }

            // Cap nhat trang thai giao dich + don hang thanh PAID (goi applyVnPayCallbackResult() dong 330)
            applyVnPayCallbackResult(transaction, params);
            return VnPayIpnResponse.of("00", "Confirm Success");
        } catch (Exception e) {
            log.error("Unexpected error handling VNPay IPN: {}", e.getMessage(), e);
            return VnPayIpnResponse.of("99", "Unknown error");
        }
    }

    private void validateOrderForPayment(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new AppException(ErrorCode.PAYMENT_CREATE_FAILED,
                    localizationUtils.getMessage("payment.order.cancelled"));
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new AppException(ErrorCode.PAYMENT_TRANSACTION_ALREADY_EXISTS,
                    localizationUtils.getMessage("payment.order.already_paid"));
        }
        if (order.getTotalMoney() == null || Math.round(order.getTotalMoney()) <= 0) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.order.invalid_amount"));
        }
    }

    private void cancelExistingPendingTransactions(Long orderId) {
        List<PaymentTransaction> pendingTransactions = paymentTransactionRepository
                .findByOrderIdAndStatus(orderId, TransactionStatus.PENDING);

        if (!pendingTransactions.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            for (PaymentTransaction tx : pendingTransactions) {
                tx.setStatus(TransactionStatus.CANCELLED);
                tx.setResponseMessage("Hủy tự động để tạo giao dịch thanh toán mới");
                tx.setUpdatedAt(now);
                log.info("Đã hủy giao dịch treo cũ ID: {}", tx.getId());
            }
            paymentTransactionRepository.saveAll(pendingTransactions);
        }
    }

    @Override
    @Transactional
    // Tao callback gia lap thanh toan thanh cong/that bai khi test Sandbox noi bo, tu ky HMAC roi goi handleVnPayReturn() (dong 75)
    public VnPayReturnResponse simulateVnPayReturn(String txnRef, String responseCode, String bankCode) {
        PaymentTransaction transaction = paymentTransactionRepository.findByTransactionId(txnRef)
                .orElseThrow(() -> new AppException(ErrorCode.PAYMENT_TRANSACTION_NOT_FOUND,
                        localizationUtils.getMessage("payment.transaction.not_found")));

        String resolvedCode = (responseCode != null && !responseCode.isBlank()) ? responseCode.trim() : "00";
        String resolvedBank = (bankCode != null && !bankCode.isBlank()) ? bankCode.trim() : "NCB";
        String payDate = VnPayUtil.formatVietnamTime(VnPayUtil.nowInVietnam()); // Goi VnPayUtil dong 143 & 147
        String txNo = "00".equals(resolvedCode)
                ? String.valueOf(System.currentTimeMillis() % 100000000L)
                : "0";

        Map<String, String> params = new HashMap<>();
        params.put("vnp_TmnCode", vnPayConfig.effectiveTmnCode());
        params.put("vnp_Amount", String.valueOf(transaction.getAmount() * 100));
        params.put("vnp_BankCode", resolvedBank);
        params.put("vnp_BankTranNo", "VNP" + txNo);
        params.put("vnp_CardType", "ATM");
        params.put("vnp_OrderInfo", transaction.getDescription() != null
                ? transaction.getDescription()
                : "Thanh toan don hang #" + transaction.getOrder().getId());
        params.put("vnp_PayDate", payDate);
        params.put("vnp_ResponseCode", resolvedCode);
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_TransactionNo", txNo);
        params.put("vnp_TransactionStatus", resolvedCode);

        // Tu ky bang hmacSHA512 (VnPayUtil.java dong 29 & 55) roi chuyen sang handleVnPayReturn() (dong 75)
        String hashData = VnPayUtil.buildHashData(params);
        String secureHash = VnPayUtil.hmacSHA512(vnPayConfig.effectiveHashSecret(), hashData);
        params.put("vnp_SecureHash", secureHash);

        return handleVnPayReturn(params); // Goi handleVnPayReturn() o PaymentServiceImpl.java (dong 75)
    }

    // Dong goi tham so VNPay, ky HMAC-SHA512 va luu PaymentTransaction PENDING vao DB
    private VnPayPaymentResponse createVnPayPayment(Order order, String bankCode, String locale) {
        String effectiveTmn = vnPayConfig.effectiveTmnCode();
        String effectiveSecret = vnPayConfig.effectiveHashSecret();

        long amountVnd = Math.round(order.getTotalMoney());
        String txnRef = generateVnPayTxnRef(order.getId());
        String ipAddress = getClientIpSafely();
        int expireMinutes = vnPayConfig.getExpireMinutes() > 0 ? vnPayConfig.getExpireMinutes() : 15;

        ZonedDateTime createTimeVn = VnPayUtil.nowInVietnam();
        ZonedDateTime expireTimeVn = createTimeVn.plusMinutes(expireMinutes);

        String orderInfo = "Thanh toan don hang #" + order.getId();
        String resolvedLocale = "en".equalsIgnoreCase(locale) ? "en" : "vn";

        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", vnPayConfig.getVersion());
        vnpParams.put("vnp_Command", vnPayConfig.getCommand());
        vnpParams.put("vnp_TmnCode", effectiveTmn);
        vnpParams.put("vnp_Amount", String.valueOf(amountVnd * 100));
        vnpParams.put("vnp_CurrCode", vnPayConfig.getCurrCode());
        vnpParams.put("vnp_TxnRef", txnRef);
        vnpParams.put("vnp_OrderInfo", orderInfo);
        vnpParams.put("vnp_OrderType", vnPayConfig.getOrderType());
        vnpParams.put("vnp_Locale", resolvedLocale);
        vnpParams.put("vnp_ReturnUrl", vnPayConfig.getReturnUrl());
        vnpParams.put("vnp_IpAddr", ipAddress);
        vnpParams.put("vnp_CreateDate", VnPayUtil.formatVietnamTime(createTimeVn));
        vnpParams.put("vnp_ExpireDate", VnPayUtil.formatVietnamTime(expireTimeVn));
        if (bankCode != null && !bankCode.isBlank()) {
            vnpParams.put("vnp_BankCode", bankCode.trim());
        }

        String hashData = VnPayUtil.buildHashData(vnpParams);
        String secureHash = VnPayUtil.hmacSHA512(effectiveSecret, hashData);
        String paymentUrl = vnPayConfig.isRealConfigPresent()
                ? VnPayUtil.buildPaymentUrl(vnPayConfig.getPayUrl(), vnpParams, effectiveSecret)
                : buildLocalSandboxUrl(txnRef, order.getId(), amountVnd, orderInfo);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiredAt = now.plusMinutes(expireMinutes);

        PaymentTransaction transaction = PaymentTransaction.builder()
                .order(order)
                .paymentMethod(order.getPaymentMethod())
                .gatewayType(GatewayType.VNPAY)
                .transactionId(txnRef)
                .amount(amountVnd)
                .currency(vnPayConfig.getCurrCode())
                .description(orderInfo)
                .status(TransactionStatus.PENDING)
                .requestData(serializeJsonSafely(vnpParams))
                .paymentUrl(paymentUrl)
                .returnUrl(vnPayConfig.getReturnUrl())
                .signature(secureHash)
                .ipAddress(ipAddress)
                .expiredAt(expiredAt)
                .createdAt(now)
                .updatedAt(now)
                .build();

        paymentTransactionRepository.save(transaction);
        log.info("Created VNPay payment transaction {} for order {}, amount={} VND", txnRef, order.getId(), amountVnd);

        return VnPayPaymentResponse.builder()
                .orderId(order.getId())
                .transactionId(txnRef)
                .paymentUrl(paymentUrl)
                .amount(amountVnd)
                .currency(vnPayConfig.getCurrCode())
                .gateway(GatewayType.VNPAY)
                .status(TransactionStatus.PENDING)
                .expiredAt(expiredAt)
                .build();
    }

    private String buildLocalSandboxUrl(String txnRef, Long orderId, long amountVnd, String orderInfo) {
        String frontendBase = "http://localhost:3000";
        String configured = vnPayConfig.getFrontendReturnUrl();
        if (configured != null && !configured.isBlank()) {
            try {
                java.net.URI parsed = java.net.URI.create(configured.trim());
                if (parsed.getScheme() != null && parsed.getAuthority() != null) {
                    frontendBase = parsed.getScheme() + "://" + parsed.getAuthority();
                }
            } catch (Exception ignored) {
            }
        }
        return org.springframework.web.util.UriComponentsBuilder
                .fromUriString(frontendBase + "/payment/vnpay-sandbox")
                .queryParam("txnRef", txnRef)
                .queryParam("orderId", orderId)
                .queryParam("amount", amountVnd)
                .queryParam("orderInfo", orderInfo)
                .build()
                .encode()
                .toUriString();
    }

    private void applyVnPayCallbackResult(PaymentTransaction transaction, Map<String, String> params) {
        LocalDateTime now = LocalDateTime.now();
        String responseCode = params.get("vnp_ResponseCode");
        String transactionStatus = params.get("vnp_TransactionStatus");
        String vnpTransactionNo = params.get("vnp_TransactionNo");
        String bankTranNo = params.get("vnp_BankTranNo");

        boolean isSuccess = "00".equals(responseCode)
                && (transactionStatus == null || "00".equals(transactionStatus));

        // VNPay trả về "0" khi giao dịch thất bại/hủy trước bước ngân hàng; tránh đụng unique constraint
        if (vnpTransactionNo != null && !vnpTransactionNo.isBlank() && !"0".equals(vnpTransactionNo)) {
            transaction.setGatewayTransactionId(vnpTransactionNo);
        }
        if (bankTranNo != null && !bankTranNo.isBlank()) {
            transaction.setExternalTransactionId(bankTranNo);
        }

        transaction.setResponseCode(responseCode);
        transaction.setResponseMessage(VnPayUtil.getResponseMessage(responseCode));
        transaction.setResponseData(serializeJsonSafely(params));
        transaction.setSignature(params.get("vnp_SecureHash"));
        transaction.setUpdatedAt(now);

        Order order = transaction.getOrder();
        if (isSuccess) {
            transaction.setStatus(TransactionStatus.SUCCESS);
            transaction.setPaidAt(now);

            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(now);
            orderRepository.save(order);
            log.info("Order {} paid successfully via VNPay, txnRef={}, vnp_TransactionNo={}",
                    order.getId(), transaction.getTransactionId(), vnpTransactionNo);
        } else {
            if ("24".equals(responseCode)) {
                transaction.setStatus(TransactionStatus.CANCELLED);
            } else if ("11".equals(responseCode)) {
                transaction.setStatus(TransactionStatus.EXPIRED);
            } else {
                transaction.setStatus(TransactionStatus.FAILED);
            }
            log.warn("VNPay payment failed/cancelled for order {}, txnRef={}, responseCode={}",
                    order.getId(), transaction.getTransactionId(), responseCode);
        }

        paymentTransactionRepository.save(transaction);
    }

    private boolean isAmountMatching(String vnpAmountStr, Long expectedAmountVnd) {
        if (vnpAmountStr == null || expectedAmountVnd == null) {
            return false;
        }
        try {
            long receivedAmount = Long.parseLong(vnpAmountStr);
            return receivedAmount == expectedAmountVnd * 100L;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String generateVnPayTxnRef(Long orderId) {
        int randomSuffix = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "VNP" + orderId + "_" + System.currentTimeMillis() + "_" + randomSuffix;
    }

    private String getClientIpSafely() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpServletRequest request = servletAttributes.getRequest();
            return VnPayUtil.getClientIpAddress(request);
        }
        return "127.0.0.1";
    }

    private String serializeJsonSafely(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.warn("Failed to serialize VNPay payload to JSON: {}", e.getMessage());
            return data.toString();
        }
    }


    // Lay danh sach giao dich VNPay cua 1 don hang cho khach (chi chu don moi duoc xem)
    @Override
    public List<PaymentTransaction> getTransactionsByOrder(Long orderId, User requester) {
        List<PaymentTransaction> transactions = paymentTransactionRepository
                .findByOrderIdOrderByCreatedAtDesc(orderId);

        if (!transactions.isEmpty()) {
            Order order = transactions.get(0).getOrder();
            if (!order.getUser().getId().equals(requester.getId())) {
                throw new AppException(ErrorCode.UNAUTHORIZED,
                        localizationUtils.getMessage("auth.error.unauthorized"));
            }
        }

        return transactions;
    }

    // Xem chi tiet 1 giao dich cu the (chi chu so huu don hang moi duoc xem)
    @Override
    public PaymentTransaction getTransactionById(Long transactionId, User requester) {
        PaymentTransaction transaction = paymentTransactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        "Không tìm thấy giao dịch"));

        if (!transaction.getOrder().getUser().getId().equals(requester.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED,
                    localizationUtils.getMessage("auth.error.unauthorized"));
        }

        return transaction;
    }

    // Lay lich su toan bo giao dich thanh toan cua chinh user do
    @Override
    public List<PaymentTransaction> getTransactionsByUser(Long userId, User requester) {
        if (!requester.getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED,
                    localizationUtils.getMessage("auth.error.unauthorized"));
        }

        return paymentTransactionRepository.findByUserId(userId);
    }

    // Nguoi dung chu dong huy giao dich dang PENDING (chua thanh toan)
    @Override
    @Transactional
    public void cancelPendingTransaction(Long transactionId, User requester) {
        PaymentTransaction transaction = getTransactionById(transactionId, requester); // Goi getTransactionById() o PaymentServiceImpl.java (dong 435)

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    "Chỉ có thể hủy giao dịch đang chờ thanh toán");
        }

        transaction.setStatus(TransactionStatus.CANCELLED);
        transaction.setResponseMessage("Người dùng hủy giao dịch");
        paymentTransactionRepository.save(transaction);

        log.info("Transaction {} cancelled by user {}", transactionId, requester.getId());
    }


    // Admin xem danh sach giao dich cua 1 don hang bat ky
    @Override
    public List<PaymentTransaction> getTransactionsByOrderForAdmin(Long orderId) {
        List<PaymentTransaction> transactions = paymentTransactionRepository
                .findByOrderIdOrderByCreatedAtDesc(orderId);

        log.info("Admin retrieved {} transactions for order {}", transactions.size(), orderId);
        return transactions;
    }

    // Admin xem lich su giao dich cua 1 user bat ky
    @Override
    public List<PaymentTransaction> getTransactionsByUserForAdmin(Long userId) {
        List<PaymentTransaction> transactions = paymentTransactionRepository.findByUserId(userId);

        log.info("Admin retrieved {} transactions for user {}", transactions.size(), userId);
        return transactions;
    }

    // Admin xem chi tiet 1 giao dich bat ky theo transactionId
    @Override
    public PaymentTransaction getTransactionByIdForAdmin(Long transactionId) {
        PaymentTransaction transaction = paymentTransactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        "Không tìm thấy giao dịch"));

        log.info("Admin retrieved transaction {}", transactionId);
        return transaction;
    }

    // Admin lay toan bo giao dich trong he thong
    @Override
    public List<PaymentTransaction> getAllTransactions() {
        List<PaymentTransaction> transactions = paymentTransactionRepository.findAll();

        log.info("Admin retrieved all transactions, total: {}", transactions.size());
        return transactions;
    }


    // Quet cac giao dich PENDING da qua thoi han expiredAt va chuyen sang trang thai EXPIRED (duoc PaymentScheduler goi moi 5 phut)
    @Override
    @Transactional
    public void processExpiredTransactions() {
        LocalDateTime now = LocalDateTime.now();

        List<PaymentTransaction> expiredTransactions = paymentTransactionRepository
                .findExpiredTransactionsByStatus(TransactionStatus.PENDING);

        for (PaymentTransaction transaction : expiredTransactions) {
            if (transaction.getExpiredAt() != null
                    && transaction.getExpiredAt().isBefore(now)) {
                transaction.setStatus(TransactionStatus.EXPIRED);
                transaction.setResponseMessage("Giao dịch hết hạn");
                paymentTransactionRepository.save(transaction);

                log.info("Transaction {} marked as expired", transaction.getId());
            }
        }

        log.info("Processed {} expired transactions", expiredTransactions.size());
    }

    // Admin cap nhat trang thai thanh toan (PAID/UNPAID) cho don COD da giao/hoan tat (don online khong duoc sua thu cong)
    @Override
    @Transactional
    public void updateOrderPaymentStatus(Long orderId, PaymentStatus paymentStatus, User admin) {
        String roleName = admin.getRole() != null ? admin.getRole().getName() : null;
        if (!"ADMIN".equalsIgnoreCase(roleName) && !"ROLE_ADMIN".equalsIgnoreCase(roleName)) {
            throw new AppException(ErrorCode.UNAUTHORIZED,
                    localizationUtils.getMessage("auth.error.unauthorized"));
        }

        if (paymentStatus != PaymentStatus.PAID && paymentStatus != PaymentStatus.UNPAID) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.status.invalid"));
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND,
                        localizationUtils.getMessage("order.error.not_found")));

        if (order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.DELIVERED) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.status.order_not_completed"));
        }

        PaymentMethod paymentMethod = order.getPaymentMethod();
        if (paymentMethod == null) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.method.required"));
        }

        boolean hasSuccessfulTransaction = paymentTransactionRepository
                .findByOrderIdAndStatus(orderId, TransactionStatus.SUCCESS)
                .stream()
                .findFirst()
                .isPresent();

        if (hasSuccessfulTransaction) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.status.cannot_change_online"));
        }

        boolean isCOD = paymentMethod.getName().equalsIgnoreCase("COD");
        if (!isCOD) {
            throw new AppException(ErrorCode.INVALID_ARGUMENT,
                    localizationUtils.getMessage("payment.status.only_cod_completed"));
        }

        PaymentStatus oldStatus = order.getPaymentStatus();
        order.setPaymentStatus(paymentStatus);

        if (paymentStatus == PaymentStatus.PAID) {
            order.setPaidAt(LocalDateTime.now());
            log.info("Admin {} marked order {} as PAID", admin.getId(), orderId);
        } else {
            order.setPaidAt(null);
            log.info("Admin {} marked order {} as UNPAID", admin.getId(), orderId);
        }

        orderRepository.save(order);

        log.info("Order {} payment status changed from {} to {} by admin {}",
                orderId, oldStatus, paymentStatus, admin.getId());
    }
}