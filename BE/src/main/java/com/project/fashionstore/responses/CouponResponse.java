package com.project.fashionstore.responses;

import com.project.fashionstore.base.BaseResponse;
import com.project.fashionstore.entity.Coupon;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;



import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CouponResponse extends BaseResponse {
    private Long id;

    private String code;

    private String name;

    private Boolean active;

    @JsonProperty("discount_amount")
    private Double discountAmount;

    @JsonProperty("is_percent")
    private Boolean isPercent;

    private String attribute;

    private String operator;

    private String value;

    @JsonProperty("apply_to_all")
    private Boolean applyToAll;

    @JsonProperty("product_id")
    private Long productId;

    @JsonProperty("product_name")
    private String productName;

    @JsonProperty("assigned_user_id")
    private Long assignedUserId;

    @JsonProperty("assigned_user_name")
    private String assignedUserName;

    @JsonProperty("assigned_user_phone")
    private String assignedUserPhone;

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

    @JsonProperty("used_count")
    private Integer usedCount;

    private Boolean used;

    @JsonProperty("used_at")
    private LocalDateTime usedAt;

    private Boolean expired;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductInfo {
        private Long id;
        private String name;
        private String thumbnail;
        private Double price;
    }

    public static CouponResponse fromCoupon(Coupon coupon) {
        if (coupon == null) return null;

        CouponResponse response = CouponResponse.builder()
                .id(coupon.getId())
                .code(coupon.getCode())
                .name(coupon.getName())
                .active(coupon.getActive())
                .discountAmount(coupon.getDiscountAmount())
                .isPercent(coupon.getIsPercent())
                .attribute(coupon.getAttribute())
                .operator(coupon.getOperator())
                .value(coupon.getValue())
                .applyToAll(coupon.getApplyToAll())
                .minOrderValue(coupon.getMinOrderValue() != null ? coupon.getMinOrderValue() : 0.0)
                .maxDiscountAmount(coupon.getMaxDiscountAmount())
                .startsAt(coupon.getStartsAt())
                .expiresAt(coupon.getExpiresAt())
                .usageLimit(coupon.getUsageLimit())
                .usedCount(coupon.getUsedCount() != null ? coupon.getUsedCount() : 0)
                .used(coupon.getUsed())
                .usedAt(coupon.getUsedAt())
                .expired(coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(LocalDateTime.now()))
                .build();

        response.setCreatedAt(coupon.getCreatedAt());
        response.setUpdatedAt(coupon.getUpdatedAt());

        if (coupon.getProduct() != null) {
            response.setProductId(coupon.getProduct().getId());
            response.setProductName(coupon.getProduct().getName());
        } else {
            response.setProductId(null);
            response.setProductName(null);
        }

        if (coupon.getAssignedUser() != null) {
            response.setAssignedUserId(coupon.getAssignedUser().getId());
            response.setAssignedUserName(coupon.getAssignedUser().getFullName());
            response.setAssignedUserPhone(coupon.getAssignedUser().getPhoneNumber());
        }

        return response;
    }
}