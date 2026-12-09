package com.project.fashionstore.enums;

import lombok.Getter;

@Getter
public enum TransactionStatus {
    PENDING("Đang chờ thanh toán"),
    PROCESSING("Đang xử lý"),
    SUCCESS("Thành công"),
    FAILED("Thất bại"),
    CANCELLED("Đã hủy"),
    EXPIRED("Hết hạn"),
    REFUNDED("Đã hoàn tiền"),
    PARTIAL_REFUND("Hoàn một phần");

    private final String description;

    TransactionStatus(String description) {
        this.description = description;
    }
}