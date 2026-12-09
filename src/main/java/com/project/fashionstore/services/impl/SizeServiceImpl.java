package com.project.fashionstore.services.impl;

import com.project.fashionstore.entity.SizeProduct;
import com.project.fashionstore.repositories.SizeProductRepository; // Đổi import
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SizeServiceImpl {

    private final SizeProductRepository sizeProductRepository;

    public List<SizeProduct> getSizeList(Long productId) {
        try {
            return sizeProductRepository.findByProductId(productId);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }
}