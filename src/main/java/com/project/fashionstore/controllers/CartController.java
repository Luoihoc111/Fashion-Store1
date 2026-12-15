package com.project.fashionstore.controllers;

import com.project.fashionstore.dtos.CartVerifyRequest;
import com.project.fashionstore.responses.CartVerifyResponse;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.services.CartService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${api.prefix}/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final LocalizationUtils localizationUtils;

    // API cong khai kiem tra lai gio hang (ton kho va gia moi nhat) truoc khi dat don
    @PostMapping("/public/verify")
    public ResponseEntity<?> verifyCart(@RequestBody CartVerifyRequest request) {
        try {
            // Goi ham verifyCart() o CartServiceImpl.java (dong 31)
            CartVerifyResponse response = cartService.verifyCart(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
}