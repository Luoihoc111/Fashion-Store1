package com.project.fashionstore.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CouponItemDTO {

    private Long id;
    private String code;
    private String name;

    @JsonProperty("discount_amount")
    private Double discountAmount;

    @JsonProperty("is_percent")
    private Boolean isPercent;

    private String description;
    private String reason;

    private Boolean applyToAll;
    private Long productId;

    private String couponType;
    private String productName;
    private String applicableScope;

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

    @JsonProperty("assigned_to_user")
    private Boolean assignedToUser;
}