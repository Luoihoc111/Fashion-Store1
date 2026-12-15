package com.project.fashionstore.controllers;

import com.project.fashionstore.config.VnPayConfig;
import com.project.fashionstore.dtos.*;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.TransactionStatus;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.PaymentTransactionRepository;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.responses.VnPayIpnResponse;
import com.project.fashionstore.responses.VnPayReturnResponse;
import com.project.fashionstore.services.OrderService;
import com.project.fashionstore.services.PaymentService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;
import com.project.fashionstore.enums.GatewayType;

import java.net.URI;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("${api.prefix}/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderService orderService;
    private final UserService userService;
    private final LocalizationUtils localizationUtils;
    private final VnPayConfig vnPayConfig;


    /**
     * User tạo thanh toán cho đơn hàng của mình
     */
    @PostMapping("/user/create/{orderId}")
    public ResponseEntity<ResponseObject> createPayment(
            @PathVariable Long orderId,
            @RequestParam String gateway,
            @RequestParam(required = false) String bankCode,
            @RequestParam(required = false, defaultValue = "vn") String locale,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {

            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)
            log.info("=== START CREATE PAYMENT ===");
            log.info("OrderId: {}", orderId);
            log.info("Gateway: {}", gateway);
            log.info("User: {}", user.getId());
            // Kiem tra don hang ton tai va thuoc dung user hien tai (goi getOrderEntity() o OrderServiceImpl.java dong 513)
            Order order = orderService.getOrderEntity(orderId, user);
            log.info("Order found: {}", order);
            log.info("Order total: {}", order.getTotalMoney());
            GatewayType gatewayType;
            try {
                gatewayType = GatewayType.valueOf(gateway.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_ARGUMENT,
                        "Cổng thanh toán không hợp lệ: " + gateway);
            }

            // Tao giao dich thanh toan VNPay va sinh paymentUrl (goi createPayment() o PaymentServiceImpl.java dong 56)
            Object response = paymentService.createPayment(order, gatewayType, bankCode, locale);
            log.info("Payment response: {}", response);
            return ResponseEntity.ok(new ResponseObject(
                    localizationUtils.getMessage("payment.create.success"),
                    HttpStatus.OK,
                    response
            ));
        } catch (AppException e) {
            log.error("Error creating payment: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error creating payment: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION,
                    localizationUtils.getMessage("payment.error.create_failed"));
        }
    }

    /**
     * VNPay Return URL: người dùng được chuyển hướng về sau khi thanh toán trên cổng VNPay
     */
    @GetMapping("/public/vnpay/return")
    public ResponseEntity<?> vnPayReturn(@RequestParam Map<String, String> params) {
        log.info("Received VNPay return callback, txnRef={}, responseCode={}",
                params.get("vnp_TxnRef"), params.get("vnp_ResponseCode"));

        // Xac minh chu ky & cap nhat PAID (goi handleVnPayReturn() o PaymentServiceImpl.java dong 73)
        VnPayReturnResponse result = paymentService.handleVnPayReturn(params);
        return buildFrontendRedirect(result); // Goi buildFrontendRedirect() o PaymentController.java (dong 125)
    }

    /**
     * Giả lập kết quả thanh toán VNPay Sandbox nội bộ khi chưa cấu hình merchant thật
     */
    @GetMapping("/public/vnpay/simulate")
    public ResponseEntity<?> simulateVnPayPayment(
            @RequestParam String txnRef,
            @RequestParam(defaultValue = "00") String responseCode,
            @RequestParam(defaultValue = "NCB") String bankCode
    ) {
        log.info("Simulating local VNPay sandbox result: txnRef={}, responseCode={}, bankCode={}",
                txnRef, responseCode, bankCode);
        // Goi simulateVnPayReturn() o PaymentServiceImpl.java (dong 196)
        VnPayReturnResponse result = paymentService.simulateVnPayReturn(txnRef, responseCode, bankCode);
        return buildFrontendRedirect(result); // Goi buildFrontendRedirect() o PaymentController.java (dong 125)
    }

    // Chuyen huong trinh duyet khach ve trang ket qua Frontend (/payment/vnpay-return)
    private ResponseEntity<?> buildFrontendRedirect(VnPayReturnResponse result) {
        String frontendReturnUrl = vnPayConfig.getFrontendReturnUrl();
        if (frontendReturnUrl != null && !frontendReturnUrl.isBlank()) {
            URI redirectUri = UriComponentsBuilder.fromUriString(frontendReturnUrl)
                    .queryParam("orderId", result.getOrderId())
                    .queryParam("transactionId", result.getTransactionId())
                    .queryParam("status", result.getTransactionStatus())
                    .queryParam("paymentStatus", result.getPaymentStatus())
                    .queryParam("responseCode", result.getResponseCode())
                    .build()
                    .toUri();
            HttpHeaders headers = new HttpHeaders();
            headers.setLocation(redirectUri);
            return new ResponseEntity<>(headers, HttpStatus.FOUND);
        }

        return ResponseEntity.ok(new ResponseObject(
                result.getMessage(),
                HttpStatus.OK,
                result
        ));
    }

    /**
     * VNPay IPN URL: webhook server-to-server do VNPay gọi để xác nhận kết quả giao dịch
     */
    @GetMapping("/public/vnpay/ipn")
    public ResponseEntity<VnPayIpnResponse> vnPayIpn(@RequestParam Map<String, String> params) {
        log.info("Received VNPay IPN callback, txnRef={}, responseCode={}",
                params.get("vnp_TxnRef"), params.get("vnp_ResponseCode"));

        // Webhook server-to-server do VNPay goi ngam -> goi handleVnPayIpn() o PaymentServiceImpl.java (dong 120)
        VnPayIpnResponse ipnResponse = paymentService.handleVnPayIpn(params);
        return ResponseEntity.ok(ipnResponse);
    }

    /**
     * User xem các transactions của đơn hàng mình
     */
    @GetMapping("/user/transactions/order/{orderId}")
    public ResponseEntity<ResponseObject> getUserTransactionsByOrder(
            @PathVariable Long orderId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionsByOrder() o PaymentServiceImpl.java (dong 418)
            List<PaymentTransaction> transactions = paymentService.getTransactionsByOrder(orderId, user);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy danh sách giao dịch thành công",
                    HttpStatus.OK,
                    transactions
            ));
        } catch (Exception e) {
            log.error("Error getting transactions: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * User xem chi tiết transaction của mình
     */
    // Nguoi dung xem chi tiet giao dich cu the cua minh theo transactionId
    @GetMapping("/user/transactions/{transactionId}")
    public ResponseEntity<ResponseObject> getUserTransaction(
            @PathVariable Long transactionId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionById() o PaymentServiceImpl.java (dong 435)
            PaymentTransaction transaction = paymentService.getTransactionById(transactionId, user);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy thông tin giao dịch thành công",
                    HttpStatus.OK,
                    transaction
            ));
        } catch (Exception e) {
            log.error("Error getting transaction: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * User xem lịch sử giao dịch của bản thân
     */
    // Nguoi dung xem lich su toan bo giao dich thanh toan cua ban than
    @GetMapping("/user/transactions/history")
    public ResponseEntity<ResponseObject> getUserTransactionHistory(
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionsByUser() o PaymentServiceImpl.java (dong 450)
            List<PaymentTransaction> transactions = paymentService.getTransactionsByUser(user.getId(), user);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy lịch sử giao dịch thành công",
                    HttpStatus.OK,
                    transactions
            ));
        } catch (Exception e) {
            log.error("Error getting user transactions: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * User hủy transaction đang pending của mình
     */
    // Nguoi dung chu dong huy giao dich VNPay dang PENDING (chua thanh toan)
    @PatchMapping("/user/transactions/{transactionId}/cancel")
    public ResponseEntity<ResponseObject> cancelUserTransaction(
            @PathVariable Long transactionId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User user = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            paymentService.cancelPendingTransaction(transactionId, user); // Goi cancelPendingTransaction() o PaymentServiceImpl.java (dong 462)

            return ResponseEntity.ok(new ResponseObject(
                    "Hủy giao dịch thành công",
                    HttpStatus.OK,
                    null
            ));
        } catch (Exception e) {
            log.error("Error cancelling transaction: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * Admin xem tất cả transactions của một đơn hàng bất kỳ
     */
    // Admin xem danh sach giao dich cua 1 don hang bat ky (can quyen PAYMENT_VIEW)
    @PreAuthorize("hasAuthority('PAYMENT_VIEW')")
    @GetMapping("/admin/transactions/order/{orderId}")
    public ResponseEntity<ResponseObject> getAdminTransactionsByOrder(
            @PathVariable Long orderId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionsByOrderForAdmin() o PaymentServiceImpl.java (dong 480)
            List<PaymentTransaction> transactions = paymentService.getTransactionsByOrderForAdmin(orderId);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy danh sách giao dịch thành công",
                    HttpStatus.OK,
                    transactions
            ));
        } catch (Exception e) {
            log.error("Error getting transactions: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * Admin xem tất cả transactions của một user
     */
    // Admin xem lich su giao dich cua 1 user bat ky (can quyen PAYMENT_VIEW)
    @PreAuthorize("hasAuthority('PAYMENT_VIEW')")
    @GetMapping("/admin/transactions/user/{userId}")
    public ResponseEntity<ResponseObject> getAdminTransactionsByUser(
            @PathVariable Long userId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionsByUserForAdmin() o PaymentServiceImpl.java (dong 490)
            List<PaymentTransaction> transactions = paymentService.getTransactionsByUserForAdmin(userId);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy lịch sử giao dịch thành công",
                    HttpStatus.OK,
                    transactions
            ));
        } catch (Exception e) {
            log.error("Error getting user transactions: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * Admin xem chi tiết bất kỳ transaction nào
     */
    // Admin xem chi tiet 1 giao dich bat ky (can quyen PAYMENT_VIEW)
    @PreAuthorize("hasAuthority('PAYMENT_VIEW')")
    @GetMapping("/admin/transactions/{transactionId}")
    public ResponseEntity<ResponseObject> getAdminTransaction(
            @PathVariable Long transactionId,
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            // Goi getTransactionByIdForAdmin() o PaymentServiceImpl.java (dong 499)
            PaymentTransaction transaction = paymentService.getTransactionByIdForAdmin(transactionId);

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy thông tin giao dịch thành công",
                    HttpStatus.OK,
                    transaction
            ));
        } catch (Exception e) {
            log.error("Error getting transaction: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }

    /**
     * Admin xem tất cả transactions trong hệ thống
     */
    // Admin xem tat ca giao dich trong he thong (can quyen PAYMENT_VIEW)
    @PreAuthorize("hasAuthority('PAYMENT_VIEW')")
    @GetMapping("/admin/transactions")
    public ResponseEntity<ResponseObject> getAllTransactions(
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        try {
            String extractedToken = authorizationHeader.substring(7);
            User admin = userService.getUserDetailsFromToken(extractedToken); // Goi getUserDetailsFromToken() o UserServiceImpl.java (dong 159)

            List<PaymentTransaction> transactions = paymentService.getAllTransactions(); // Goi getAllTransactions() o PaymentServiceImpl.java (dong 510)

            return ResponseEntity.ok(new ResponseObject(
                    "Lấy tất cả giao dịch thành công",
                    HttpStatus.OK,
                    transactions
            ));
        } catch (Exception e) {
            log.error("Error getting all transactions: {}", e.getMessage());
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, e.getMessage());
        }
    }
}