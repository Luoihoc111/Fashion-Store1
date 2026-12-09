package com.project.fashionstore.controllers;

import com.project.fashionstore.dtos.ProductDTO;
import com.project.fashionstore.base.PageResponse;
import com.project.fashionstore.responses.ProductResponse;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.responses.TopThumbnailResponse;
import com.project.fashionstore.services.FileService;
import com.project.fashionstore.services.ProductService;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("${api.prefix}/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;
    private final FileService fileService;
    private final LocalizationUtils localizationUtils;

    @GetMapping("/public/{id}")
    public ResponseEntity<ProductResponse> getProductDetail(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductDetail(id));
    }

    @GetMapping("/public/search")
    public ResponseEntity<PageResponse<ProductResponse>> searchProducts(
            @RequestParam(defaultValue = "ALL") String keyword,
            @RequestParam(defaultValue = "0") Long categoryId,
            @RequestParam(defaultValue = "0") Double minPrice,
            @RequestParam(defaultValue = "0") Double maxPrice,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "asc") String sortBy
    ) {
        List<Sort.Order> orders = new ArrayList<>();

        if (sortBy.equalsIgnoreCase("desc") ||
                sortBy.equalsIgnoreCase("price_desc") ||
                sortBy.equalsIgnoreCase("original_price_desc")) {

            orders.add(new Sort.Order(Sort.Direction.DESC, "originalPrice").nullsFirst());
            orders.add(new Sort.Order(Sort.Direction.DESC, "price"));

        } else {

            orders.add(new Sort.Order(Sort.Direction.ASC, "originalPrice").nullsLast());
            orders.add(new Sort.Order(Sort.Direction.ASC, "price"));
        }

        Sort sort = Sort.by(orders);
        Pageable pageable = PageRequest.of(page, limit, sort);

        Page<ProductResponse> productPage = productService.searchProducts(
                keyword, categoryId, minPrice, maxPrice, active, pageable
        );

        return ResponseEntity.ok(PageResponse.of(productPage));
    }



    @GetMapping("/public/images/{imageName:.+}")
    public ResponseEntity<Resource> loadImage(@PathVariable String imageName) {
        try {
            Resource resource = fileService.loadImage(imageName);

            if (resource == null || !resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = fileService.getContentType(imageName);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=2592000") // 30 ngày
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + imageName + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @PostMapping(value = "/admin/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> createProduct(
            @ModelAttribute ProductDTO dto,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
            @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        ProductResponse response = productService.createProduct(dto, thumbnail, images);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    @PutMapping(value = "/admin/update/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @ModelAttribute ProductDTO dto,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
            @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, dto, thumbnail, images));
    }

    @PreAuthorize("hasAuthority('PRODUCT_DELETE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(localizationUtils.getMessage("product.delete.success"));
    }

    @GetMapping("/public/thumbnails")
    public ResponseEntity<List<TopThumbnailResponse>> getTopDiscountThumbnails() {
        return ResponseEntity.ok(productService.getTopDiscountThumbnails());
    }

    @DeleteMapping("/public/delete-all-images")
    public ResponseEntity<String> deleteAllImages() {
        fileService.deleteAllFiles();
        return ResponseEntity.ok("Đã xóa toàn bộ ảnh trên Cloudinary thành công.");
    }
}