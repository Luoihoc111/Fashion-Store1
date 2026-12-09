package com.project.fashionstore.controllers;

import com.project.fashionstore.config.VnPayConfig;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.enums.TransactionStatus;
import com.project.fashionstore.responses.VnPayIpnResponse;
import com.project.fashionstore.responses.VnPayPaymentResponse;
import com.project.fashionstore.responses.VnPayReturnResponse;
import com.project.fashionstore.services.OrderService;
import com.project.fashionstore.services.PaymentService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerVnPayTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private OrderService orderService;

    @Mock
    private UserService userService;

    @Mock
    private LocalizationUtils localizationUtils;

    private VnPayConfig vnPayConfig;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        vnPayConfig = new VnPayConfig();
        PaymentController controller = new PaymentController(
                paymentService,
                orderService,
                userService,
                localizationUtils,
                vnPayConfig
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .addPlaceholderValue("api.prefix", "/api/v1")
                .build();
    }

    @Test
    void createPayment_vnpay_shouldReturnPaymentUrlPayload() throws Exception {
        User user = User.builder().id(5L).build();
        Order order = Order.builder().id(10L).totalMoney(250000.0).build();
        VnPayPaymentResponse paymentResponse = VnPayPaymentResponse.builder()
                .orderId(10L)
                .transactionId("VNP10_123")
                .paymentUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_Amount=25000000")
                .amount(250000L)
                .currency("VND")
                .gateway(GatewayType.VNPAY)
                .status(TransactionStatus.PENDING)
                .expiredAt(LocalDateTime.now().plusMinutes(15))
                .build();

        when(userService.getUserDetailsFromToken("jwt-token")).thenReturn(user);
        when(orderService.getOrderEntity(10L, user)).thenReturn(order);
        when(paymentService.createPayment(order, GatewayType.VNPAY, "NCB", "vn")).thenReturn(paymentResponse);
        when(localizationUtils.getMessage("payment.create.success")).thenReturn("Tạo thanh toán thành công");

        mockMvc.perform(post("/api/v1/payment/user/create/10")
                        .param("gateway", "VNPAY")
                        .param("bankCode", "NCB")
                        .header("Authorization", "Bearer jwt-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order_id").value(10))
                .andExpect(jsonPath("$.data.transaction_id").value("VNP10_123"))
                .andExpect(jsonPath("$.data.payment_url").value(paymentResponse.getPaymentUrl()));
    }

    @Test
    void vnPayIpn_shouldSerializePascalCaseRspCodeAndMessage() throws Exception {
        when(paymentService.handleVnPayIpn(anyMap()))
                .thenReturn(VnPayIpnResponse.of("00", "Confirm Success"));

        mockMvc.perform(get("/api/v1/payment/public/vnpay/ipn")
                        .param("vnp_TxnRef", "VNP10_123")
                        .param("vnp_ResponseCode", "00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"))
                .andExpect(jsonPath("$.Message").value("Confirm Success"));
    }

    @Test
    void vnPayReturn_whenFrontendUrlBlank_shouldReturnJson() throws Exception {
        VnPayReturnResponse returnResponse = VnPayReturnResponse.builder()
                .orderId(10L)
                .transactionId("VNP10_123")
                .gatewayTransactionId("998877")
                .amount(250000L)
                .responseCode("00")
                .transactionStatus(TransactionStatus.SUCCESS)
                .paymentStatus(PaymentStatus.PAID)
                .message("Giao dịch thanh toán thành công")
                .build();

        when(paymentService.handleVnPayReturn(anyMap())).thenReturn(returnResponse);

        mockMvc.perform(get("/api/v1/payment/public/vnpay/return")
                        .param("vnp_TxnRef", "VNP10_123")
                        .param("vnp_ResponseCode", "00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order_id").value(10))
                .andExpect(jsonPath("$.data.transaction_status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.payment_status").value("PAID"));
    }

    @Test
    void vnPayReturn_whenFrontendUrlConfigured_shouldRedirect() throws Exception {
        vnPayConfig.setFrontendReturnUrl("http://localhost:3000/payment-result");

        VnPayReturnResponse returnResponse = VnPayReturnResponse.builder()
                .orderId(10L)
                .transactionId("VNP10_123")
                .responseCode("00")
                .transactionStatus(TransactionStatus.SUCCESS)
                .paymentStatus(PaymentStatus.PAID)
                .message("Giao dịch thanh toán thành công")
                .build();

        when(paymentService.handleVnPayReturn(anyMap())).thenReturn(returnResponse);

        mockMvc.perform(get("/api/v1/payment/public/vnpay/return")
                        .param("vnp_TxnRef", "VNP10_123")
                        .param("vnp_ResponseCode", "00"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "http://localhost:3000/payment-result?orderId=10&transactionId=VNP10_123&status=SUCCESS&paymentStatus=PAID&responseCode=00"));
    }
}
