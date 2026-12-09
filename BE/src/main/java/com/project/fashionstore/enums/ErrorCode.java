package com.project.fashionstore.enums;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    /* ========================= SYSTEM ========================= */
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(9998, "Invalid key", HttpStatus.BAD_REQUEST),
    DATABASE_ERROR(5001, "Database error occurred", HttpStatus.INTERNAL_SERVER_ERROR),
    INTERNAL_ERROR(5002, "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),
    SERVICE_UNAVAILABLE(5003, "Service temporarily unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    EXTERNAL_API_ERROR(5004, "External API error", HttpStatus.BAD_GATEWAY),
    FILE_UPLOAD_FAILED(5005,"File up;oad fail",HttpStatus.BAD_REQUEST),
    OPERATION_NOT_ALLOWED(5006,"Sản phẩm đã được mua trong đơn hàng hợp lệ, không thể xoá",HttpStatus.BAD_REQUEST),
    /* ========================= AUTH ========================= */
    USER_EXISTED(1001, "User already exists", HttpStatus.BAD_REQUEST),
    USER_NOT_EXISTED(1002, "User not found", HttpStatus.NOT_FOUND),
    USERNAME_INVALID(1003, "Username must be at least {min} characters", HttpStatus.BAD_REQUEST),
    INVALID_PASSWORD(1004, "Password must be at least {min} characters", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1005, "Authentication required", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1006, "You do not have permission", HttpStatus.FORBIDDEN),
    FORBIDDEN(1007, "Forbidden access", HttpStatus.FORBIDDEN),
    INVALID_DOB(1008, "Your age must be at least {min}", HttpStatus.BAD_REQUEST),
    USER_BLOCKED(1009, "User account has been blocked", HttpStatus.FORBIDDEN),
    /* ========================= CATEGORY ========================= */
    CATEGORY_DUPLICATE(1201, "Category already exists", HttpStatus.BAD_REQUEST),
    CATEGORY_NOT_FOUND(1202, "Category not found", HttpStatus.NOT_FOUND),
    CATEGORY_HAS_PRODUCTS(1203, "Category contains products and cannot be deleted", HttpStatus.BAD_REQUEST),
    CATEGORY_INACTIVE(1204, "Category is inactive", HttpStatus.BAD_REQUEST),
    /* ========================= PRODUCT ========================= */
    PRODUCT_NOT_FOUND(2001, "Product not found", HttpStatus.NOT_FOUND),
    OUT_OF_STOCK(2002, "Product is out of stock", HttpStatus.BAD_REQUEST),
    PRODUCT_NOT_AVAILABLE(2003, "Product is not available", HttpStatus.BAD_REQUEST),
    PRICE_CHANGED(2004, "Product price has changed", HttpStatus.BAD_REQUEST),
    PRODUCT_DUPLICATE(2005, "Product already exists", HttpStatus.BAD_REQUEST),

    // Thêm vào enum ErrorCode.java, trước dấu chấm phẩy cuối cùng

    // Payment error codes
    PAYMENT_ERROR(1070, "Payment processing error", HttpStatus.BAD_REQUEST),
    PAYMENT_CREATE_FAILED(1071, "Failed to create payment", HttpStatus.BAD_REQUEST),
    PAYMENT_INVALID_SIGNATURE(1072, "Invalid payment signature", HttpStatus.BAD_REQUEST),
    PAYMENT_TRANSACTION_NOT_FOUND(1073, "Payment transaction not found", HttpStatus.NOT_FOUND),
    PAYMENT_GATEWAY_NOT_SUPPORTED(1074, "Payment gateway not supported", HttpStatus.BAD_REQUEST),
    PAYMENT_TRANSACTION_ALREADY_EXISTS(1075, "Payment transaction already exists for this order", HttpStatus.BAD_REQUEST),
    PAYMENT_CALLBACK_FAILED(1076, "Payment callback processing failed", HttpStatus.BAD_REQUEST),
    PAYMENT_EXPIRED(1077, "Payment transaction has expired", HttpStatus.BAD_REQUEST),
    /* ========================= COUPON ========================= */
    COUPON_DUPLICATE(2301, "Coupon code already exists", HttpStatus.BAD_REQUEST),
    COUPON_NOT_FOUND(2302, "Coupon not found", HttpStatus.NOT_FOUND),
    /* ========================= SHIPPING ========================= */
    SHIPPING_ERROR(2101, "Cannot process shipping", HttpStatus.BAD_REQUEST),

    /* ========================= REVENUE ========================= */
    REVENUE_INVALID_RANGE(2201, "Sai định dạng thời gian, yêu cầu MM/YYYY", HttpStatus.BAD_REQUEST),
    REVENUE_NO_DATA(2202, "Không có dữ liệu doanh thu trong khoảng thời gian này", HttpStatus.NOT_FOUND),
    REVENUE_EXPORT_FAILED(2203, "Xuất file Excel thất bại", HttpStatus.INTERNAL_SERVER_ERROR),

    /* ========================= ORDER ========================= */
    CART_EMPTY(3001, "Cart is empty", HttpStatus.BAD_REQUEST),
    CART_ITEM_NOT_FOUND(3002, "Cart item not found", HttpStatus.NOT_FOUND),
    ORDER_NOT_FOUND(3003, "Order not found", HttpStatus.NOT_FOUND),
    ORDER_CANNOT_BE_CANCELLED(3004, "Order cannot be cancelled", HttpStatus.BAD_REQUEST),
    INVALID_QUANTITY(3005, "Invalid product quantity", HttpStatus.BAD_REQUEST),

    /* ========================= REQUEST ERRORS ========================= */
    VALIDATION_ERROR(4001, "Validation failed", HttpStatus.BAD_REQUEST),
    INVALID_JSON(4002, "Invalid JSON format", HttpStatus.BAD_REQUEST),
    INVALID_ARGUMENT(4003, "Invalid argument", HttpStatus.BAD_REQUEST),
    RESOURCE_NOT_FOUND(4004, "Resource not found", HttpStatus.NOT_FOUND),
    ENDPOINT_NOT_FOUND(4005, "Endpoint not found", HttpStatus.NOT_FOUND),
    DATA_NOT_FOUND(4006, "Data not found", HttpStatus.NOT_FOUND),
    JSON_MAPPING_ERROR(4007, "Error mapping JSON", HttpStatus.BAD_REQUEST),
    INVALID_REQUEST_BODY(4008, "Invalid request body", HttpStatus.BAD_REQUEST),
    MISSING_REQUIRED_FIELD(4009, "Missing required field", HttpStatus.BAD_REQUEST);

    private final int code;
    private final String message;
    private final HttpStatus statusCode;

    ErrorCode(int code, String message, HttpStatus statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }
}
