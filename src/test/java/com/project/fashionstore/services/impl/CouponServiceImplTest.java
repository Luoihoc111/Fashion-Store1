package com.project.fashionstore.services.impl;

import com.project.fashionstore.components.SecurityUtils;
import com.project.fashionstore.dtos.CartItemDTO;
import com.project.fashionstore.dtos.CouponDTO;
import com.project.fashionstore.dtos.GrantCouponDTO;
import com.project.fashionstore.entity.Coupon;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.repositories.CouponRepository;
import com.project.fashionstore.repositories.ProductRepository;
import com.project.fashionstore.repositories.UserRepository;
import com.project.fashionstore.responses.CouponAvailableResponse;
import com.project.fashionstore.responses.CouponResponse;
import com.project.fashionstore.responses.OrderCalculationResponse;
import com.project.fashionstore.utils.LocalizationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceImplTest {

    @Mock
    private CouponRepository couponRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private LocalizationUtils localizationUtils;

    private CouponServiceImpl couponService;

    @BeforeEach
    void setUp() {
        lenient().when(localizationUtils.getMessage(anyString())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(localizationUtils.getMessage(anyString(), any())).thenAnswer(inv -> inv.getArgument(0));
        couponService = new CouponServiceImpl(
                couponRepository,
                productRepository,
                userRepository,
                securityUtils,
                localizationUtils
        );
    }

    @Test
    void grantCouponToUsers_shouldCreateUniqueCouponsPerUser() {
        User u1 = User.builder().id(13L).fullName("User 13").phoneNumber("0378253676").build();
        User u2 = User.builder().id(15L).fullName("User 15").phoneNumber("0900000001").build();
        Product p = Product.builder().id(12L).name("Giày Adidas").price(1650000.0).originalPrice(1290000.0).build();

        when(productRepository.findById(12L)).thenReturn(Optional.of(p));
        when(userRepository.findById(13L)).thenReturn(Optional.of(u1));
        when(userRepository.findById(15L)).thenReturn(Optional.of(u2));
        when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

        GrantCouponDTO dto = GrantCouponDTO.builder()
                .userIds(List.of(13L, 15L))
                .codePrefix("VIP")
                .name("Ưu đãi thành viên")
                .discountAmount(15.0)
                .isPercent(true)
                .applyToAll(false)
                .productId(12L)
                .minOrderValue(500000.0)
                .maxDiscountAmount(200000.0)
                .startsAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(7))
                .usageLimit(1)
                .build();

        List<CouponResponse> res = couponService.grantCouponToUsers(dto);

        assertEquals(2, res.size());
        assertTrue(res.get(0).getCode().startsWith("VIP-13-"));
        assertTrue(res.get(1).getCode().startsWith("VIP-15-"));
        assertEquals(13L, res.get(0).getAssignedUserId());
        assertEquals(12L, res.get(0).getProductId());
        assertEquals(0.0, res.get(0).getMinOrderValue());
        assertEquals(200000.0, res.get(0).getMaxDiscountAmount());
        assertEquals(1, res.get(0).getUsageLimit());
    }

    @Test
    void createCoupon_shouldRejectInvalidDateRange() {
        when(couponRepository.findByCode("BADDATE")).thenReturn(Optional.empty());
        CouponDTO dto = CouponDTO.builder()
                .code("BADDATE")
                .name("Bad Date")
                .active(true)
                .discountAmount(50000.0)
                .isPercent(false)
                .applyToAll(true)
                .startsAt(LocalDateTime.now().plusDays(5))
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();

        AppException ex = assertThrows(AppException.class, () -> couponService.createCoupon(dto));
        assertEquals(ErrorCode.INVALID_ARGUMENT, ex.getErrorCode());
    }

    @Test
    void calculateCouponValue_shouldRespectUserScopeExpirationAndMaxCap() {
        User currentUser = User.builder().id(13L).build();
        User otherUser = User.builder().id(99L).build();
        Product product = Product.builder().id(12L).name("Giày").price(1650000.0).originalPrice(1000000.0).build();

        Coupon validPersonal = Coupon.builder()
                .id(1L).code("MINE20").name("20% off").active(true)
                .discountAmount(20.0).isPercent(true).applyToAll(true)
                .minOrderValue(500000.0).maxDiscountAmount(150000.0)
                .assignedUser(currentUser)
                .startsAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(5))
                .usageLimit(1).usedCount(0)
                .build();

        Coupon otherUserCoupon = Coupon.builder()
                .id(2L).code("OTHER50").name("Other").active(true)
                .discountAmount(500000.0).isPercent(false).applyToAll(true)
                .assignedUser(otherUser)
                .build();

        Coupon expiredCoupon = Coupon.builder()
                .id(3L).code("EXPIRED").name("Old").active(true)
                .discountAmount(500000.0).isPercent(false).applyToAll(true)
                .expiresAt(LocalDateTime.now().minusHours(1))
                .build();

        when(securityUtils.getLoggedInUser()).thenReturn(currentUser);
        when(productRepository.findById(12L)).thenReturn(Optional.of(product));
        when(couponRepository.findByCode("MINE20")).thenReturn(Optional.of(validPersonal));
        when(couponRepository.findByCode("OTHER50")).thenReturn(Optional.of(otherUserCoupon));
        when(couponRepository.findByCode("EXPIRED")).thenReturn(Optional.of(expiredCoupon));

        OrderCalculationResponse calc = couponService.calculateCouponValue(
                List.of("MINE20", "OTHER50", "EXPIRED"),
                List.of(CartItemDTO.builder().productId(12L).quantity(1).build())
        );

        assertEquals(1000000.0, calc.getSubTotal());
        // 20% of 1,000,000 = 200,000, capped by maxDiscountAmount = 150,000
        assertEquals(150000.0, calc.getGlobalDiscount());
        assertEquals(850000.0, calc.getTotalMoney());
        assertEquals("MINE20", calc.getCouponCode());
    }

    @Test
    void getApplicableCoupons_shouldSplitValidAndInvalidByPriceAndExpiry() {
        User currentUser = User.builder().id(13L).build();
        Product product = Product.builder().id(12L).name("Giày").price(1650000.0).originalPrice(300000.0).build();

        Coupon eligibleProductCoupon = Coupon.builder()
                .id(10L).code("SP30K").name("Giảm SP").active(true)
                .discountAmount(30000.0).isPercent(false).applyToAll(false).product(product)
                .minOrderValue(0.0)
                .expiresAt(LocalDateTime.now().plusDays(2))
                .usedCount(0).build();

        Coupon minTooHigh = Coupon.builder()
                .id(11L).code("MIN500K").name("Đơn 500k").active(true)
                .discountAmount(50000.0).isPercent(false).applyToAll(true)
                .minOrderValue(500000.0)
                .usedCount(0).build();

        when(securityUtils.getLoggedInUser()).thenReturn(currentUser);
        when(productRepository.findById(12L)).thenReturn(Optional.of(product));
        when(couponRepository.findActiveAvailableForUser(13L))
                .thenReturn(List.of(eligibleProductCoupon, minTooHigh));

        CouponAvailableResponse res = couponService.getApplicableCoupons(
                List.of(CartItemDTO.builder().productId(12L).quantity(1).build())
        );

        assertEquals(1, res.getValid().size());
        assertEquals("SP30K", res.getValid().get(0).getCode());
        assertEquals(1, res.getInvalid().size());
        assertEquals("MIN500K", res.getInvalid().get(0).getCode());
    }
}

