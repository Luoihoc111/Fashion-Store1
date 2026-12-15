package com.project.fashionstore.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "vnpay")
public class VnPayConfig {

    public static final String LOCAL_SANDBOX_TMN_CODE = "FASHIONSTORE_SANDBOX";
    public static final String LOCAL_SANDBOX_HASH_SECRET = "FASHIONSTORE_LOCAL_VNPAY_SANDBOX_SECRET_2026_HMAC512";

    private String tmnCode;
    private String hashSecret;
    private String payUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private String returnUrl = "http://localhost:8090/api/v1/payment/public/vnpay/return";
    private String frontendReturnUrl = "";
    private String version = "2.1.0";
    private String command = "pay";
    private String orderType = "other";
    private String currCode = "VND";
    private int expireMinutes = 15;

    // Kiem tra da cau hinh ma merchant that (tmnCode & hashSecret) trong application.yml chua
    public boolean isRealConfigPresent() {
        return tmnCode != null && !tmnCode.isBlank()
                && hashSecret != null && !hashSecret.isBlank();
    }

    // Tra ve tmnCode that neu co, nguoc lai dung ma sandbox noi bo de test tren may local
    public String effectiveTmnCode() {
        return (tmnCode != null && !tmnCode.isBlank()) ? tmnCode.trim() : LOCAL_SANDBOX_TMN_CODE;
    }

    // Tra ve hashSecret that neu co, nguoc lai dung secret sandbox noi bo
    public String effectiveHashSecret() {
        return (hashSecret != null && !hashSecret.isBlank()) ? hashSecret.trim() : LOCAL_SANDBOX_HASH_SECRET;
    }
}

