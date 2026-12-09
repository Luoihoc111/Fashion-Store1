package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.entity.Order;
import com.project.fashionstore.enums.PaymentStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderResponse {
    private Long id;

    @JsonProperty("user_id")
    private Long userId;

    @JsonProperty("fullname")
    private String fullName;

    @JsonProperty("phone_number")
    private String phoneNumber;

    @JsonProperty("email")
    private String email;

    private String address;
    private String note;

    @JsonProperty("order_date")
    private LocalDate orderDate;

    private String status;

    @JsonProperty("total_money")
    private Double totalMoney;

    @JsonProperty("shipping_address")
    private String shippingAddress;

    @JsonProperty("shipping_date")
    private LocalDate shippingDate;

    @JsonProperty("payment_method")
    private String paymentMethod;

    @JsonProperty("coupon_code")
    private String couponCode;

    @JsonProperty("coupon_discount")
    private Double couponDiscount;

    @JsonProperty("order_details")
    private List<OrderDetailResponse> orderDetails;

    @JsonProperty("tracking_number")
    private String trackingNumber;

    @JsonProperty("cancellation_reason")
    private String cancellationReason;

    @JsonProperty("payment_status")
    private PaymentStatus paymentStatus;

    @JsonProperty("paid_at")
    private LocalDateTime paidAt;

    @JsonProperty("has_successful_transaction")
    private Boolean hasSuccessfulTransaction;

    @JsonProperty("payment_gateway")
    private String paymentGateway;

    @JsonProperty("transaction_id")
    private String transactionId;

    public static OrderResponse fromOrder(Order order) {
        OrderResponse orderResponse = OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUser().getId())
                .fullName(order.getFullName())
                .email(order.getEmail())
                .phoneNumber(order.getPhoneNumber())
                .address(order.getAddress())
                .note(order.getNote())
                .orderDate(order.getOrderDate())
                .status(order.getStatus().toString())
                .totalMoney(order.getTotalMoney())
                .shippingAddress(order.getAddress())
                .shippingDate(order.getShippingDate())
                .paymentMethod(order.getPaymentMethod() != null ? order.getPaymentMethod().getName() : null)
                .trackingNumber(order.getTrackingNumber())
                .cancellationReason(order.getCancellationReason())
                .build();

        if (order.getCoupon() != null && Boolean.TRUE.equals(order.getCoupon().getApplyToAll())) {
            orderResponse.setCouponCode(order.getCoupon().getCode());
            orderResponse.setCouponDiscount(order.getCoupon().getDiscountAmount());
        }

        orderResponse.setPaymentStatus(order.getPaymentStatus() != null
                ? order.getPaymentStatus()
                : PaymentStatus.UNPAID);
        orderResponse.setPaidAt(order.getPaidAt());

        if (order.getOrderDetails() != null && !order.getOrderDetails().isEmpty()) {
            orderResponse.setOrderDetails(
                    order.getOrderDetails().stream()
                            .map(OrderDetailResponse::fromOrderDetail)
                            .collect(Collectors.toList())
            );
        } else {
            orderResponse.setOrderDetails(new ArrayList<>());
        }

        return orderResponse;
    }
}