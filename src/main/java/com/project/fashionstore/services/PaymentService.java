package com.project.fashionstore.services;

import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.responses.VnPayIpnResponse;
import com.project.fashionstore.responses.VnPayReturnResponse;

import java.util.List;
import java.util.Map;

public interface PaymentService {

    /**
     * Tạo thanh toán cho đơn hàng
     */
    Object createPayment(Order order, GatewayType gatewayType) throws Exception;

    /**
     * Tạo thanh toán cho đơn hàng với tùy chọn ngân hàng và ngôn ngữ hiển thị (VNPay)
     */
    Object createPayment(Order order, GatewayType gatewayType, String bankCode, String locale) throws Exception;

    /**
     * Xử lý callback Return URL từ VNPay sau khi người dùng hoàn tất thanh toán
     */
    VnPayReturnResponse handleVnPayReturn(Map<String, String> params);

    /**
     * Giả lập callback VNPay Sandbox nội bộ khi chưa cấu hình merchant thật
     */
    VnPayReturnResponse simulateVnPayReturn(String txnRef, String responseCode, String bankCode);

    /**
     * Xử lý IPN (Instant Payment Notification) từ hệ thống VNPay
     */
    VnPayIpnResponse handleVnPayIpn(Map<String, String> params);

    /**
     * User lấy danh sách transactions của order của mình
     */
    List<PaymentTransaction> getTransactionsByOrder(Long orderId, User requester);

    /**
     * User lấy chi tiết transaction của mình
     */
    PaymentTransaction getTransactionById(Long transactionId, User requester);

    /**
     * User lấy danh sách transactions của chính mình
     */
    List<PaymentTransaction> getTransactionsByUser(Long userId, User requester);

    /**
     * User hủy transaction đang pending của mình
     */
    void cancelPendingTransaction(Long transactionId, User requester);

    /**
     * Admin lấy tất cả transactions của một order bất kỳ
     */
    List<PaymentTransaction> getTransactionsByOrderForAdmin(Long orderId);

    /**
     * Admin lấy tất cả transactions của một user bất kỳ
     */
    List<PaymentTransaction> getTransactionsByUserForAdmin(Long userId);

    /**
     * Admin lấy chi tiết bất kỳ transaction nào
     */
    PaymentTransaction getTransactionByIdForAdmin(Long transactionId);

    /**
     * Admin lấy tất cả transactions trong hệ thống
     */
    List<PaymentTransaction> getAllTransactions();

    /**
     * Xử lý các transaction hết hạn (chạy theo schedule)
     */
    void processExpiredTransactions();

    /**
     * Admin cập nhật trạng thái thanh toán cho đơn COD đã hoàn thành
     */
    void updateOrderPaymentStatus(Long orderId, PaymentStatus paymentStatus, User admin);
}