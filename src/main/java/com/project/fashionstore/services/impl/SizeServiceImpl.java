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

    // Lay danh sach tat ca size va ton kho cua 1 san pham theo productId
    public List<SizeProduct> getSizeList(Long productId) {
        try {
            return sizeProductRepository.findByProductId(productId);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }
}