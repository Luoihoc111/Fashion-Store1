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

    // Cong khai: xem chi tiet 1 san pham (kem gia, mo ta, size/ton kho, anh theo mau)
    @GetMapping("/public/{id}")
    public ResponseEntity<ProductResponse> getProductDetail(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductDetail(id)); // Goi getProductDetail() o ProductServiceImpl.java (dong 349)
    }

    // Cong khai: tim kiem va loc san pham theo tu khoa, danh muc, khoang gia, sap xep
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

        // Goi searchProducts() o ProductServiceImpl.java (dong 370)
        Page<ProductResponse> productPage = productService.searchProducts(
                keyword, categoryId, minPrice, maxPrice, active, pageable
        );

        return ResponseEntity.ok(PageResponse.of(productPage));
    }



    // Cong khai: tai anh san pham tu Cloudinary ve trinh duyet
    @GetMapping("/public/images/{imageName:.+}")
    public ResponseEntity<Resource> loadImage(@PathVariable String imageName) {
        try {
            // Goi loadImage() o FileServiceImpl.java (dong 164)
            Resource resource = fileService.loadImage(imageName);

            if (resource == null || !resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = fileService.getContentType(imageName); // Goi getContentType() o FileServiceImpl.java (dong 68)

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=2592000") // 30 ngày
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + imageName + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Admin tao san pham moi kem upload anh & size (can quyen PRODUCT_CREATE)
    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    @PostMapping(value = "/admin/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> createProduct(
            @ModelAttribute ProductDTO dto,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
            @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        // Goi createProduct() o ProductServiceImpl.java (dong 56)
        ProductResponse response = productService.createProduct(dto, thumbnail, images);
        return ResponseEntity.ok(response);
    }

    // Admin cap nhat san pham, ton kho, anh (can quyen PRODUCT_UPDATE)
    @PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
    @PutMapping(value = "/admin/update/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @ModelAttribute ProductDTO dto,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
            @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, dto, thumbnail, images)); // Goi updateProduct() dong 139
    }

    // Admin xoa mem san pham (can quyen PRODUCT_DELETE)
    @PreAuthorize("hasAuthority('PRODUCT_DELETE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable long id) {
        productService.deleteProduct(id); // Goi deleteProduct() o ProductServiceImpl.java (dong 326)
        return ResponseEntity.ok(localizationUtils.getMessage("product.delete.success"));
    }

    // Cong khai: lay cac san pham giam gia manh nhat theo tung danh muc de hien o muc Sale
    @GetMapping("/public/thumbnails")
    public ResponseEntity<List<TopThumbnailResponse>> getTopDiscountThumbnails() {
        return ResponseEntity.ok(productService.getTopDiscountThumbnails()); // Goi getTopDiscountThumbnails() dong 415
    }

    // Xoa toan bo anh trong thu muc Cloudinary (chi dung khi don dep du lieu test)
    @DeleteMapping("/public/delete-all-images")
    public ResponseEntity<String> deleteAllImages() {
        fileService.deleteAllFiles(); // Goi deleteAllFiles() o FileServiceImpl.java
        return ResponseEntity.ok("Đã xóa toàn bộ ảnh trên Cloudinary thành công.");
    }
}