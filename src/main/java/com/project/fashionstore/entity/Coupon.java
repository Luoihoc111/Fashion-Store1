package com.project.fashionstore.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.project.fashionstore.base.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Coupon extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "attribute", length = 100)
    private String attribute;

    @Column(name = "operator", length = 100)
    private String operator;

    @Column(name = "value", length = 100)
    private String value;

    @Column(name = "discount_amount", nullable = false)
    private Double discountAmount;

    @Column(name = "is_percent", nullable = false)
    private Boolean isPercent;

    @Column(name = "apply_to_all")
    @Builder.Default
    private Boolean applyToAll = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    @JsonIgnoreProperties({"coupons", "productImages", "sizeProducts"})
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_user_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "password", "role", "roles"})
    private User assignedUser;

    @Column(name = "min_order_value", nullable = false)
    @Builder.Default
    private Double minOrderValue = 0.0;

    @Column(name = "max_discount_amount")
    private Double maxDiscountAmount;

    @Column(name = "starts_at")
    private LocalDateTime startsAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    @Builder.Default
    private Integer usedCount = 0;

    @Column(name = "used")
    private Boolean used;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @PrePersist
    protected void onCreate() {
        if (active == null) {
            active = true;
        }
        if (applyToAll == null) {
            applyToAll = false;
        }
        if (minOrderValue == null) {
            minOrderValue = 0.0;
        }
        if (usedCount == null) {
            usedCount = 0;
        }
    }

    public boolean isPercent() {
        return Boolean.TRUE.equals(isPercent);
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    public boolean isApplyToAll() {
        return Boolean.TRUE.equals(applyToAll);
    }

    public boolean isWithinValidityWindow(LocalDateTime now) {
        if (startsAt != null && now.isBefore(startsAt)) {
            return false;
        }
        if (expiresAt != null && now.isAfter(expiresAt)) {
            return false;
        }
        return true;
    }

    public boolean hasRemainingUsage() {
        if (Boolean.TRUE.equals(used)) {
            return false;
        }
        if (usageLimit != null) {
            int current = usedCount != null ? usedCount : 0;
            return current < usageLimit;
        }
        return true;
    }

    public boolean isAccessibleByUser(User user) {
        if (assignedUser == null) {
            return true;
        }
        return user != null && assignedUser.getId().equals(user.getId());
    }
}