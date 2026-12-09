package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.Coupon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCode(String couponCode);
    List<Coupon> findByApplyToAllTrueAndActiveTrue();

    @Query("SELECT c FROM Coupon c LEFT JOIN FETCH c.product LEFT JOIN FETCH c.assignedUser " +
            "WHERE c.active = true AND (c.assignedUser IS NULL OR (:userId IS NOT NULL AND c.assignedUser.id = :userId))")
    List<Coupon> findActiveAvailableForUser(@Param("userId") Long userId);

    @Query("SELECT c FROM Coupon c WHERE " +
            "(:keyword IS NULL OR :keyword = '' OR " +
            "   LOWER(c.code) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "   LOWER(c.code) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT('% ', :keyword, '%'))) " +
            "AND (:active IS NULL OR c.active = :active)")
    Page<Coupon> searchCoupons(
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Query("SELECT c FROM Coupon c WHERE c.product.id = :productId")
    List<Coupon> findByProductId(@Param("productId") Long productId);

    @Query("SELECT c FROM Coupon c WHERE c.code LIKE CONCAT(:baseCode, '%')")
    List<Coupon> findByCodeStartingWith(@Param("baseCode") String baseCode);
}