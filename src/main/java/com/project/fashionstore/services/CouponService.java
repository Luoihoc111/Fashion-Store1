package com.project.fashionstore.services;

import com.project.fashionstore.dtos.CartItemDTO;
import com.project.fashionstore.dtos.CouponDTO;
import com.project.fashionstore.dtos.GrantCouponDTO;
import com.project.fashionstore.entity.Coupon;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.CouponAvailableResponse;
import com.project.fashionstore.responses.CouponResponse;
import com.project.fashionstore.responses.OrderCalculationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CouponService {
    CouponResponse createCoupon(CouponDTO dto);

    List<CouponResponse> grantCouponToUsers(GrantCouponDTO dto);

    CouponResponse updateCoupon(Long id, CouponDTO dto);

    void deleteCoupon(Long id);

    Coupon getCouponById(Long id);

    OrderCalculationResponse calculateCouponValue(List<String> couponCodes, List<CartItemDTO> cartItems);

    boolean isCouponConditionMet(Coupon coupon, double amount, int quantity);

    double calculateDiscount(Coupon coupon, double amount);

    CouponAvailableResponse getApplicableCoupons(List<CartItemDTO> cartItems);

    List<CouponResponse> getMyCoupons(User user);

    void markCouponUsed(Coupon coupon);

    Page<CouponResponse> getAllCoupons(String keyword, Boolean active, Pageable pageable);
}