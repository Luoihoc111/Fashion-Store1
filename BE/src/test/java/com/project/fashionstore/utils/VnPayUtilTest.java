package com.project.fashionstore.utils;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VnPayUtilTest {

    private static final String TEST_SECRET = "SECRETKEY1234567890ABCDEF";

    @Test
    void buildPaymentUrlAndVerifySignature_shouldRoundTripSuccessfully() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", "TESTTMN1");
        params.put("vnp_Amount", "25000000");
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", "VNP10_1700000000_1234");
        params.put("vnp_OrderInfo", "Thanh toan don hang #10");
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", "http://localhost:8090/api/v1/payment/public/vnpay/return");
        params.put("vnp_IpAddr", "127.0.0.1");
        params.put("vnp_CreateDate", "20261208163000");

        String paymentUrl = VnPayUtil.buildPaymentUrl(
                "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html",
                params,
                TEST_SECRET
        );

        assertTrue(paymentUrl.startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?"));
        assertTrue(paymentUrl.contains("vnp_SecureHash="));

        String secureHash = paymentUrl.substring(paymentUrl.indexOf("vnp_SecureHash=") + "vnp_SecureHash=".length());
        assertEquals(128, secureHash.length());

        Map<String, String> callbackParams = new HashMap<>(params);
        callbackParams.put("vnp_SecureHash", secureHash);
        callbackParams.put("non_vnp_extra_param", "ignored");

        assertTrue(VnPayUtil.verifySignature(callbackParams, TEST_SECRET));
    }

    @Test
    void verifySignature_shouldFailWhenTamperedOrMissingHash() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", "VNP10_1700000000_1234");
        params.put("vnp_Amount", "25000000");
        params.put("vnp_ResponseCode", "00");

        String hash = VnPayUtil.hmacSHA512(TEST_SECRET, VnPayUtil.buildHashData(params));
        params.put("vnp_SecureHash", hash);

        assertTrue(VnPayUtil.verifySignature(params, TEST_SECRET));

        Map<String, String> tampered = new HashMap<>(params);
        tampered.put("vnp_Amount", "100");
        assertFalse(VnPayUtil.verifySignature(tampered, TEST_SECRET));

        Map<String, String> missingHash = new HashMap<>(params);
        missingHash.remove("vnp_SecureHash");
        assertFalse(VnPayUtil.verifySignature(missingHash, TEST_SECRET));
    }

    @Test
    void getClientIpAddress_shouldPreferForwardedHeaderAndNormalizeIpv6Localhost() {
        MockHttpServletRequest forwardedRequest = new MockHttpServletRequest();
        forwardedRequest.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
        assertEquals("203.0.113.10", VnPayUtil.getClientIpAddress(forwardedRequest));

        MockHttpServletRequest ipv6Local = new MockHttpServletRequest();
        ipv6Local.setRemoteAddr("0:0:0:0:0:0:0:1");
        assertEquals("127.0.0.1", VnPayUtil.getClientIpAddress(ipv6Local));

        assertEquals("127.0.0.1", VnPayUtil.getClientIpAddress(null));
    }
}

