package com.project.fashionstore.services;

import com.project.fashionstore.dtos.CartVerifyRequest;
import com.project.fashionstore.responses.CartVerifyResponse;

public interface CartService {

    CartVerifyResponse verifyCart(CartVerifyRequest request);

}
