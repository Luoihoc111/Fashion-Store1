package com.project.fashionstore.controllers;

import com.project.fashionstore.base.PageResponse;
import com.project.fashionstore.dtos.CartItemDTO;
import com.project.fashionstore.dtos.CartVerifyRequest;
import com.project.fashionstore.dtos.CouponDTO;
import com.project.fashionstore.dtos.GrantCouponDTO;
import com.project.fashionstore.dtos.OrderDTO;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.repositories.CouponRepository;
import com.project.fashionstore.responses.CouponAvailableResponse;
import com.project.fashionstore.responses.CouponResponse;
import com.project.fashionstore.responses.OrderCalculationResponse;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.services.CouponService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.utils.LocalizationUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("${api.prefix}/coupons")
@RequiredArgsConstructor
public class CouponController {
    private final CouponService couponService;
    private final UserService userService;
    private final LocalizationUtils localizationUtils;

    @PreAuthorize("hasAuthority('COUPON_MANAGE')")
    @GetMapping("/admin/get-all")
    public ResponseEntity<PageResponse<CouponResponse>> getAllCoupons(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {

        Pageable pageable = PageRequest.of(
                page,
                limit,
                Sort.by("name").ascending()
        );

        Page<CouponResponse> couponPage = couponService.getAllCoupons(keyword, active, pageable);

        return ResponseEntity.ok(PageResponse.of(couponPage));
    }


    @PreAuthorize("hasAuthority('COUPON_MANAGE')")
    @PostMapping("/admin/create")
    public ResponseEntity<ResponseObject> createCoupon(@Valid @RequestBody CouponDTO couponDTO) {
        CouponResponse response = couponService.createCoupon(couponDTO);
        return ResponseEntity.ok(
                new ResponseObject(localizationUtils.getMessage("coupon.create.success"), HttpStatus.OK, response)
        );
    }

    @PreAuthorize("hasAuthority('COUPON_MANAGE')")
    @PostMapping("/admin/grant")
    public ResponseEntity<ResponseObject> grantCouponToUsers(@Valid @RequestBody GrantCouponDTO dto) {
        List<CouponResponse> responses = couponService.grantCouponToUsers(dto);
        return ResponseEntity.ok(
                new ResponseObject("Đã cấp " + responses.size() + " phiếu giảm giá thành công", HttpStatus.OK, responses)
        );
    }

    @GetMapping("/user/my-coupons")
    public ResponseEntity<ResponseObject> getMyCoupons(
            @RequestHeader("Authorization") String authorizationHeader
    ) throws Exception {
        String token = authorizationHeader.substring(7);
        User user = userService.getUserDetailsFromToken(token);
        List<CouponResponse> coupons = couponService.getMyCoupons(user);
        return ResponseEntity.ok(
                new ResponseObject(localizationUtils.getMessage("coupon.get_list.success"), HttpStatus.OK, coupons)
        );
    }

    @PreAuthorize("hasAuthority('COUPON_MANAGE')")
    @PatchMapping("/admin/update/{id}")
    public ResponseEntity<ResponseObject> updateCoupon(
            @PathVariable Long id,
            @RequestBody CouponDTO couponDTO
    ) {
        CouponResponse response = couponService.updateCoupon(id, couponDTO);
        return ResponseEntity.ok(
                new ResponseObject(localizationUtils.getMessage("coupon.update.success"), HttpStatus.OK, response)
        );
    }

    @PreAuthorize("hasAuthority('COUPON_MANAGE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.ok(
                new ResponseObject(localizationUtils.getMessage("coupon.delete.success"), HttpStatus.OK, null)
        );
    }

    @PostMapping("/user/calculate")
    public ResponseEntity<ResponseObject> calculateCouponValue(@RequestBody OrderDTO orderDTO) {
        try {
            List<String> couponCodes = orderDTO.getCouponCodes();

            if (couponCodes == null && orderDTO.getCouponCode() != null) {
                couponCodes = Collections.singletonList(orderDTO.getCouponCode());
            }

            OrderCalculationResponse result = couponService.calculateCouponValue(
                    couponCodes,
                    orderDTO.getCartItems()
            );

            return ResponseEntity.ok(
                    ResponseObject.builder()
                            .status(HttpStatus.OK)
                            .message(localizationUtils.getMessage("coupon.calculate.success"))
                            .data(result)
                            .build()
            );

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    ResponseObject.builder()
                            .status(HttpStatus.BAD_REQUEST)
                            .message(e.getMessage())
                            .data(null)
                            .build()
            );
        }
    }

    @PostMapping("/user/available")
    public ResponseEntity<ResponseObject> getAvailableCoupons(@RequestBody CartVerifyRequest request) {
        try {
            CouponAvailableResponse response = couponService.getApplicableCoupons(request.getItems());

            return ResponseEntity.ok(
                    new ResponseObject(
                            localizationUtils.getMessage("coupon.get_list.success"),
                            HttpStatus.OK,
                            response
                    )
            );
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    new ResponseObject(e.getMessage(), HttpStatus.BAD_REQUEST, null)
            );
        }
    }

}
