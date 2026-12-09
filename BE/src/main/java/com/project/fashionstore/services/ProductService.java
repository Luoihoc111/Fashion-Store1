package com.project.fashionstore.services;

import com.project.fashionstore.dtos.ProductDTO;
import com.project.fashionstore.responses.ProductResponse;
import com.project.fashionstore.responses.SizeResponse;
import com.project.fashionstore.responses.TopThumbnailResponse;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ProductService {

    ProductResponse createProduct(ProductDTO dto,
                                  MultipartFile thumbnail,
                                  List<MultipartFile> images);

    ProductResponse updateProduct(Long id,
                          ProductDTO dto,
                          MultipartFile thumbnail,
                          List<MultipartFile> images);

    void deleteProduct(long id);

    ProductResponse getProductDetail(long productId);

    Page<ProductResponse> searchProducts(
            String keyword,
            Long categoryId,
            Double minPrice,
            Double maxPrice,
            Boolean active,
            Pageable pageable
    );

    List<SizeResponse> getSizesByProductId(Long productId);

    List<String> getImagesByProductId(Long productId);

    List<TopThumbnailResponse> getTopDiscountThumbnails();

}
