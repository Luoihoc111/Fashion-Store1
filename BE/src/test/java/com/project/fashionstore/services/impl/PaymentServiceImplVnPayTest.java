package com.project.fashionstore.services.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.fashionstore.config.VnPayConfig;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.PaymentMethod;
import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.OrderStatus;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.enums.TransactionStatus;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.OrderRepository;
import com.project.fashionstore.repositories.PaymentTransactionRepository;
import com.project.fashionstore.responses.VnPayIpnResponse;
import com.project.fashionstore.responses.VnPayPaymentResponse;
import com.project.fashionstore.responses.VnPayReturnResponse;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.utils.VnPayUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplVnPayTest {

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private LocalizationUtils localizationUtils;

    private VnPayConfig vnPayConfig;
    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        vnPayConfig = new VnPayConfig();
        vnPayConfig.setTmnCode("DEMO_TMN");
        vnPayConfig.setHashSecret("DEMO_SECRET_KEY_FOR_VNPAY_TESTING_123456");
        vnPayConfig.setPayUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        vnPayConfig.setReturnUrl("http://localhost:8090/api/v1/payment/public/vnpay/return");
        vnPayConfig.setVersion("2.1.0");
        vnPayConfig.setCommand("pay");
        vnPayConfig.setOrderType("other");
        vnPayConfig.setCurrCode("VND");
        vnPayConfig.setExpireMinutes(15);

        lenient().when(localizationUtils.getMessage(anyString())).thenAnswer(inv -> inv.getArgument(0));
        paymentService = new PaymentServiceImpl(
                paymentTransactionRepository,
                orderRepository,
                localizationUtils,
                vnPayConfig,
                new ObjectMapper()
        );
    }

    private Order sampleOrder(Long id, double totalMoney, OrderStatus status, PaymentStatus paymentStatus) {
        PaymentMethod pm = new PaymentMethod(1L, "vnpay");
        return Order.builder()
                .id(id)
                .totalMoney(totalMoney)
                .status(status)
                .paymentStatus(paymentStatus)
                .paymentMethod(pm)
                .phoneNumber("0901234567")
                .build();
    }

    private Map<String, String> signedCallbackParams(String txnRef, long amountVnd, String responseCode, String txNo) {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TmnCode", vnPayConfig.getTmnCode());
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_Amount", String.valueOf(amountVnd * 100L));
        params.put("vnp_OrderInfo", "Thanh toan don hang #1");
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TransactionStatus", responseCode);
        params.put("vnp_TransactionNo", txNo);
        params.put("vnp_BankCode", "NCB");
        params.put("vnp_PayDate", "20261208163500");

        String hash = VnPayUtil.hmacSHA512(vnPayConfig.getHashSecret(), VnPayUtil.buildHashData(params));
        params.put("vnp_SecureHash", hash);
        return params;
    }

    @Test
    void createPayment_vnpay_shouldCancelOldPendingAndReturnSignedPaymentUrl() throws Exception {
        Order order = sampleOrder(101L, 350000.0, OrderStatus.PENDING, PaymentStatus.UNPAID);
        PaymentTransaction oldPending = PaymentTransaction.builder()
                .id(9L)
                .order(order)
                .transactionId("OLD_TXN")
                .status(TransactionStatus.PENDING)
                .amount(350000L)
                .gatewayType(GatewayType.VNPAY)
                .build();

        when(paymentTransactionRepository.findByOrderIdAndStatus(101L, TransactionStatus.PENDING))
                .thenReturn(List.of(oldPending));
        when(paymentTransactionRepository.save(any(PaymentTransaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Object result = paymentService.createPayment(order, GatewayType.VNPAY, "NCB", "vn");

        assertInstanceOf(VnPayPaymentResponse.class, result);
        VnPayPaymentResponse response = (VnPayPaymentResponse) result;
        assertEquals(101L, response.getOrderId());
        assertEquals(350000L, response.getAmount());
        assertEquals(GatewayType.VNPAY, response.getGateway());
        assertEquals(TransactionStatus.PENDING, response.getStatus());
        assertTrue(response.getPaymentUrl().contains("vnp_Amount=35000000"));
        assertTrue(response.getPaymentUrl().contains("vnp_BankCode=NCB"));
        assertTrue(response.getPaymentUrl().contains("vnp_SecureHash="));

        assertEquals(TransactionStatus.CANCELLED, oldPending.getStatus());
        verify(paymentTransactionRepository).saveAll(List.of(oldPending));

        ArgumentCaptor<PaymentTransaction> savedCaptor = ArgumentCaptor.forClass(PaymentTransaction.class);
        verify(paymentTransactionRepository).save(savedCaptor.capture());
        assertEquals(response.getTransactionId(), savedCaptor.getValue().getTransactionId());
        assertNotNull(savedCaptor.getValue().getCreatedAt());
    }

    @Test
    void createPayment_shouldRejectPaidOrCancelledOrder() {
        Order paidOrder = sampleOrder(1L, 100000.0, OrderStatus.PENDING, PaymentStatus.PAID);
        AppException paidEx = assertThrows(AppException.class,
                () -> paymentService.createPayment(paidOrder, GatewayType.VNPAY));
        assertEquals(ErrorCode.PAYMENT_TRANSACTION_ALREADY_EXISTS, paidEx.getErrorCode());

        Order cancelledOrder = sampleOrder(2L, 100000.0, OrderStatus.CANCELLED, PaymentStatus.UNPAID);
        AppException cancelledEx = assertThrows(AppException.class,
                () -> paymentService.createPayment(cancelledOrder, GatewayType.VNPAY));
        assertEquals(ErrorCode.PAYMENT_CREATE_FAILED, cancelledEx.getErrorCode());
    }

    @Test
    void handleVnPayIpn_shouldConfirmSuccessAndMarkOrderPaid() {
        Order order = sampleOrder(55L, 500000.0, OrderStatus.PENDING, PaymentStatus.UNPAID);
        PaymentTransaction tx = PaymentTransaction.builder()
                .id(1L)
                .order(order)
                .transactionId("VNP55_1700000_1111")
                .amount(500000L)
                .status(TransactionStatus.PENDING)
                .gatewayType(GatewayType.VNPAY)
                .build();

        when(paymentTransactionRepository.findByTransactionId("VNP55_1700000_1111"))
                .thenReturn(Optional.of(tx));

        Map<String, String> params = signedCallbackParams("VNP55_1700000_1111", 500000L, "00", "14223344");
        VnPayIpnResponse ipnResponse = paymentService.handleVnPayIpn(params);

        assertEquals("00", ipnResponse.getRspCode());
        assertEquals("Confirm Success", ipnResponse.getMessage());
        assertEquals(TransactionStatus.SUCCESS, tx.getStatus());
        assertEquals("14223344", tx.getGatewayTransactionId());
        assertNotNull(tx.getPaidAt());
        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertNotNull(order.getPaidAt());
        verify(orderRepository).save(order);
        verify(paymentTransactionRepository).save(tx);
    }

    @Test
    void handleVnPayIpn_shouldValidateSignatureOrderAmountAndIdempotency() {
        Map<String, String> badSigParams = signedCallbackParams("VNP1_1", 100000L, "00", "999");
        badSigParams.put("vnp_SecureHash", "invalid");
        assertEquals("97", paymentService.handleVnPayIpn(badSigParams).getRspCode());

        Map<String, String> notFoundParams = signedCallbackParams("MISSING_TXN", 100000L, "00", "999");
        when(paymentTransactionRepository.findByTransactionId("MISSING_TXN")).thenReturn(Optional.empty());
        assertEquals("01", paymentService.handleVnPayIpn(notFoundParams).getRspCode());

        Order order = sampleOrder(2L, 200000.0, OrderStatus.PENDING, PaymentStatus.UNPAID);
        PaymentTransaction pendingTx = PaymentTransaction.builder()
                .order(order)
                .transactionId("VNP2_1")
                .amount(200000L)
                .status(TransactionStatus.PENDING)
                .gatewayType(GatewayType.VNPAY)
                .build();
        when(paymentTransactionRepository.findByTransactionId("VNP2_1")).thenReturn(Optional.of(pendingTx));

        Map<String, String> wrongAmountParams = signedCallbackParams("VNP2_1", 100000L, "00", "999");
        assertEquals("04", paymentService.handleVnPayIpn(wrongAmountParams).getRspCode());

        pendingTx.setStatus(TransactionStatus.SUCCESS);
        Map<String, String> alreadyConfirmedParams = signedCallbackParams("VNP2_1", 200000L, "00", "999");
        assertEquals("02", paymentService.handleVnPayIpn(alreadyConfirmedParams).getRspCode());
    }

    @Test
    void handleVnPayIpn_whenUserCancelled_shouldMarkCancelledAndKeepGatewayTxIdNullIfZero() {
        Order order = sampleOrder(70L, 150000.0, OrderStatus.PENDING, PaymentStatus.UNPAID);
        PaymentTransaction tx = PaymentTransaction.builder()
                .order(order)
                .transactionId("VNP70_1")
                .amount(150000L)
                .status(TransactionStatus.PENDING)
                .gatewayType(GatewayType.VNPAY)
                .build();
        when(paymentTransactionRepository.findByTransactionId("VNP70_1")).thenReturn(Optional.of(tx));

        Map<String, String> params = signedCallbackParams("VNP70_1", 150000L, "24", "0");
        VnPayIpnResponse res = paymentService.handleVnPayIpn(params);

        assertEquals("00", res.getRspCode());
        assertEquals(TransactionStatus.CANCELLED, tx.getStatus());
        assertNull(tx.getGatewayTransactionId());
        assertEquals(PaymentStatus.UNPAID, order.getPaymentStatus());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void handleVnPayReturn_shouldUpdatePendingTransactionAndBeIdempotent() {
        Order order = sampleOrder(88L, 420000.0, OrderStatus.PENDING, PaymentStatus.UNPAID);
        PaymentTransaction tx = PaymentTransaction.builder()
                .order(order)
                .transactionId("VNP88_1")
                .amount(420000L)
                .status(TransactionStatus.PENDING)
                .gatewayType(GatewayType.VNPAY)
                .build();
        when(paymentTransactionRepository.findByTransactionId("VNP88_1")).thenReturn(Optional.of(tx));

        Map<String, String> params = signedCallbackParams("VNP88_1", 420000L, "00", "887766");
        VnPayReturnResponse firstResult = paymentService.handleVnPayReturn(params);

        assertEquals(88L, firstResult.getOrderId());
        assertEquals(TransactionStatus.SUCCESS, firstResult.getTransactionStatus());
        assertEquals(PaymentStatus.PAID, firstResult.getPaymentStatus());
        assertEquals("887766", firstResult.getGatewayTransactionId());

        // Second call (after IPN or page refresh) should not re-save order
        VnPayReturnResponse secondResult = paymentService.handleVnPayReturn(params);
        assertEquals(TransactionStatus.SUCCESS, secondResult.getTransactionStatus());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void handleVnPayReturn_shouldThrowOnInvalidSignature() {
        Map<String, String> params = signedCallbackParams("VNP88_1", 420000L, "00", "887766");
        params.put("vnp_SecureHash", "tampered");

        AppException ex = assertThrows(AppException.class, () -> paymentService.handleVnPayReturn(params));
        assertEquals(ErrorCode.PAYMENT_INVALID_SIGNATURE, ex.getErrorCode());
    }
}

