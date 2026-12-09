package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.CartItemDTO;
import com.project.fashionstore.dtos.CartVerifyRequest;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.SizeProduct;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.ProductRepository;
import com.project.fashionstore.repositories.SizeProductRepository;
import com.project.fashionstore.responses.CartVerifyItemResponse;
import com.project.fashionstore.responses.CartVerifyResponse;
import com.project.fashionstore.services.CartService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final ProductRepository productRepository;
    private final SizeProductRepository sizeProductRepository;
    private final LocalizationUtils localizationUtils;

    @Override
    public CartVerifyResponse verifyCart(CartVerifyRequest request) {
        List<CartVerifyItemResponse> responses = new ArrayList<>();
        double total = 0;

        for (CartItemDTO item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, localizationUtils.getMessage("product.error.not_found")));

            SizeProduct sizeProduct = sizeProductRepository.findById(item.getSizeId())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, localizationUtils.getMessage("size.error.not_found")));

            double sellingPrice = product.getPrice();
            if (product.getOriginalPrice() != null && product.getOriginalPrice() > 0) {
                sellingPrice = product.getOriginalPrice();
            }

            Long stock = sizeProduct.getTotal();
            int quantity = item.getQuantity();
            boolean available = quantity <= stock;

            Long validQuantity = (long) quantity;
            double subtotal = sellingPrice * quantity;
            String messageKey = null;

            if (!available) {
                validQuantity = stock;
                subtotal = 0D;
                messageKey = localizationUtils.getMessage("cart.verify.out_of_stock", stock);
            }

            total += subtotal;

            responses.add(
                    CartVerifyItemResponse.builder()
                            .productId(product.getId())
                            .name(product.getName())
                            .thumbnail(product.getThumbnail())
                            .sizeId(sizeProduct.getId())
                            .size(sizeProduct.getSizeName())
                            .color(sizeProduct.getColor())
                            .quantity(quantity)
                            .validQuantity(validQuantity)
                            .availableStock(stock)
                            .price(sellingPrice)
                            .subtotal(subtotal)
                            .available(available)
                            .message(messageKey)
                            .build()
            );
        }

        return CartVerifyResponse.builder()
                .items(responses)
                .total(total)
                .build();
    }
}