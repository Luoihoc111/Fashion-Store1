package com.project.fashionstore.enums;

import lombok.Getter;

@Getter
public enum GatewayType {
    VNPAY("VNPay"),
    MOMO("MoMo"),
    ZALOPAY("ZaloPay"),
    PAYPAL("PayPal"),
    STRIPE("Stripe"),
    COD("Cash on Delivery"),
    BANK_TRANSFER("Bank Transfer");

    private final String displayName;

    GatewayType(String displayName) {
        this.displayName = displayName;
    }
}