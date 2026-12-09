package com.project.fashionstore.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponDTO {

    @NotBlank(message = "Coupon code is required")
    private String code;

    @NotBlank(message = "Coupon name is required")
    private String name;

    @NotNull(message = "Active status is required")
    private Boolean active;

    private String attribute;

    private String operator;

    private String value;

    @NotNull(message = "Discount amount is required")
    @DecimalMin(value = "0.01", message = "Discount must be positive")
    @JsonProperty("discount_amount")
    private Double discountAmount;

    @NotNull(message = "Discount type (isPercent) is required")
    @JsonProperty("is_percent")
    private Boolean isPercent;

    @JsonProperty("apply_to_all")
    private Boolean applyToAll;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("assigned_user_id")
    private Long assignedUserId;

    @JsonProperty("min_order_value")
    private Double minOrderValue;

    @JsonProperty("max_discount_amount")
    private Double maxDiscountAmount;

    @JsonProperty("starts_at")
    private LocalDateTime startsAt;

    @JsonProperty("expires_at")
    private LocalDateTime expiresAt;

    @JsonProperty("usage_limit")
    private Integer usageLimit;
}