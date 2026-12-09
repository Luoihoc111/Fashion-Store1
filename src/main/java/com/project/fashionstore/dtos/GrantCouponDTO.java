package com.project.fashionstore.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GrantCouponDTO {

    @NotEmpty(message = "Danh sách người dùng được cấp phiếu không được trống")
    @JsonProperty("user_ids")
    private List<Long> userIds;

    @JsonProperty("code_prefix")
    private String codePrefix;

    @NotBlank(message = "Tên chương trình phiếu giảm giá là bắt buộc")
    private String name;

    @NotNull(message = "Giá trị giảm là bắt buộc")
    @DecimalMin(value = "0.01", message = "Giá trị giảm phải lớn hơn 0")
    @JsonProperty("discount_amount")
    private Double discountAmount;

    @NotNull(message = "Loại giảm giá (is_percent) là bắt buộc")
    @JsonProperty("is_percent")
    private Boolean isPercent;

    @JsonProperty("apply_to_all")
    private Boolean applyToAll;

    @JsonProperty("product_id")
    private Long productId;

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

