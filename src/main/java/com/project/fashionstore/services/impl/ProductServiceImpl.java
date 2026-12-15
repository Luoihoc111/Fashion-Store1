package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.ProductDTO;
import com.project.fashionstore.dtos.ProductSizeDTO;
import com.project.fashionstore.entity.*;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.*;
import com.project.fashionstore.responses.ProductResponse;
import com.project.fashionstore.responses.SizeResponse;
import com.project.fashionstore.responses.TopThumbnailResponse;
import com.project.fashionstore.services.FileService;
import com.project.fashionstore.services.ProductService;
import com.project.fashionstore.utils.ImageUrlBuilder;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.data.domain.Pageable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;
    private final SizeProductRepository sizeProductRepository;
    private final FileService fileService;
    private final OrderDetailRepository orderDetailRepository;
    private final LocalizationUtils localizationUtils;

    // Goi FileServiceImpl.storeImage() (dong 110) de upload anh len Cloudinary
    private String safeUpload(MultipartFile f) {
        try {
            return fileService.storeImage(f);
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED, localizationUtils.getMessage("file.upload.failed"));
        }
    }

    @Override
    @Transactional
    // Admin tao san pham moi kem upload anh dai dien, anh chi tiet (co gan mau) va danh sach size/ton kho
    public ProductResponse createProduct(ProductDTO dto,
                                         MultipartFile thumbnail,
                                         List<MultipartFile> images) {

        String name = dto.getName().trim();
        if (productRepository.existsByNameAndActiveTrue(name)) {
            throw new AppException(ErrorCode.PRODUCT_DUPLICATE, localizationUtils.getMessage("product.error.duplicate", name));
        }

        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, localizationUtils.getMessage("category.error.not_found")));

        if (!category.getActive()) {
            throw new AppException(ErrorCode.CATEGORY_INACTIVE, localizationUtils.getMessage("category.error.inactive"));
        }

        // Neu co file thumbnail upload len thi day len Cloudinary (goi safeUpload() dong 45)
        String thumbName = null;
        if (thumbnail != null && !thumbnail.isEmpty()) {
            thumbName = safeUpload(thumbnail);
        } else if (dto.getThumbnailUrl() != null && !dto.getThumbnailUrl().isBlank()) {
            thumbName = dto.getThumbnailUrl().trim();
        }

        Product p = Product.builder()
                .name(name)
                .price(dto.getPrice())
                .originalPrice(dto.getOriginalPrice())
                .cost(dto.getCost())
                .weight(dto.getWeight())
                .thumbnail(thumbName)
                .description(dto.getDescription())
                .category(category)
                .sizeProducts(new ArrayList<>())
                .productType(dto.getProductType())
                .gender(dto.getGender())
                .color(dto.getColor())
                .material(dto.getMaterial())
                .brand(dto.getBrand())
                .subCategory(normalizeNullable(dto.getSubCategory())) // Goi normalizeNullable() dong 444
                .build();

        // Tao cac dong SizeProduct (Size + Mau + So luong ton kho)
        if (dto.getSizeQuantities() != null && !dto.getSizeQuantities().isEmpty()) {
            for (ProductSizeDTO sizeDto : dto.getSizeQuantities()) {
                if (sizeDto.getSizeName() == null || sizeDto.getSizeName().trim().isEmpty()) continue;
                SizeProduct sizeProduct = SizeProduct.builder()
                        .product(p)
                        .sizeName(sizeDto.getSizeName().trim())
                        .color(normalizeNullable(sizeDto.getColor()))
                        .total(sizeDto.getQuantity())
                        .build();

                p.getSizeProducts().add(sizeProduct);
            }
        }

        Product saved = productRepository.save(p);
        log.info("✅ Product saved with sizes: ID={}", saved.getId());

        // Luu cac anh phu vao ProductImage (goi saveGalleryImages() o ProductServiceImpl.java dong 297)
        saveGalleryImages(saved, images, dto.getImageColors());

        List<SizeResponse> sizes = convertSize(saved.getSizeProducts()); // Goi convertSize() dong 458

        ProductResponse response = ProductResponse.from(saved, sizes, true, true);

        List<ProductImage> freshImages = productImageRepository.findByProductId(saved.getId());
        List<String> imgUrls = freshImages.stream().map(ProductImage::getImageUrl).toList();
        // Chuyen ten anh thanh URL (goi ImageUrlBuilder.buildUrls() o ImageUrlBuilder.java dong 30)
        response.setImages(ImageUrlBuilder.buildUrls(imgUrls));
        response.setColorImages(ProductResponse.buildColorImages(freshImages));

        return response;
    }

    @Override
    @Transactional
    // Admin cap nhat san pham, ton kho theo size/mau, xoa anh cu va them anh moi
    public ProductResponse updateProduct(Long id,
                                         ProductDTO dto,
                                         MultipartFile thumbnail,
                                         List<MultipartFile> images) {

        Product p = productRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, localizationUtils.getMessage("product.error.not_found")));

        if (dto.getName() != null && !dto.getName().isBlank()) {
            String newName = dto.getName().trim();
            if (!p.getName().equalsIgnoreCase(newName) &&
                    productRepository.existsByNameAndIdNotAndActiveTrue(newName, id)) {
                throw new AppException(ErrorCode.PRODUCT_DUPLICATE, localizationUtils.getMessage("product.error.duplicate", newName));
            }
            p.setName(newName);
        }

        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND, localizationUtils.getMessage("category.error.not_found")));
            if (!category.getActive()) {
                throw new AppException(ErrorCode.CATEGORY_INACTIVE, localizationUtils.getMessage("category.error.inactive"));
            }
            p.setCategory(category);
        }

        if (dto.getActive() != null) {
            if (Boolean.FALSE.equals(dto.getActive())) {
                long activeOrders = orderDetailRepository.countActiveOrdersByProductId(id);
                if (activeOrders > 0) {
                    throw new AppException(ErrorCode.OPERATION_NOT_ALLOWED,
                            localizationUtils.getMessage("product.error.has_orders_deactivate"));
                }
                p.setActive(false);
            } else {
                if (Boolean.FALSE.equals(p.getActive())) {
                    if (productRepository.existsByNameAndIdNotAndActiveTrue(p.getName(), id)) {
                        throw new AppException(ErrorCode.PRODUCT_DUPLICATE,
                                localizationUtils.getMessage("product.error.duplicate_activate"));
                    }
                }
                p.setActive(true);
            }
        }
        if (dto.getPrice() != null) {
            p.setPrice(dto.getPrice());
        }
        if (dto.getOriginalPrice() != null) {
            if (dto.getOriginalPrice() == -1) {
                p.setOriginalPrice(null);
            } else {
                p.setOriginalPrice(dto.getOriginalPrice());
            }
        }
        if (dto.getDescription() != null) p.setDescription(dto.getDescription());
        if (dto.getWeight() != null) p.setWeight(dto.getWeight());
        if (dto.getCost() != null) p.setCost(dto.getCost());
        if (dto.getProductType() != null) p.setProductType(dto.getProductType());
        if (dto.getGender() != null) p.setGender(dto.getGender());
        if (dto.getColor() != null) p.setColor(dto.getColor());
        if (dto.getMaterial() != null) p.setMaterial(dto.getMaterial());
        if (dto.getBrand() != null) p.setBrand(dto.getBrand());
        if (dto.getSubCategory() != null) p.setSubCategory(normalizeNullable(dto.getSubCategory()));

        if (thumbnail != null && !thumbnail.isEmpty()) {
            if (p.getThumbnail() != null && !p.getThumbnail().startsWith("http")) {
                fileService.deleteImage(p.getThumbnail());
            }
            p.setThumbnail(safeUpload(thumbnail));
        } else if (dto.getThumbnailUrl() != null && !dto.getThumbnailUrl().isBlank()) {
            p.setThumbnail(dto.getThumbnailUrl().trim());
        }

        if (dto.getSizeQuantities() != null) {
            log.info("📦 Updating sizes for product ID: {}", id);
            List<SizeProduct> currentSizes = sizeProductRepository.findByProductId(id);
            List<Long> retainedIds = new ArrayList<>();

            for (ProductSizeDTO sizeDto : dto.getSizeQuantities()) {
                if (sizeDto.getSizeName() == null || sizeDto.getSizeName().trim().isEmpty()) continue;
                String cleanName = sizeDto.getSizeName().trim();
                String cleanColor = normalizeNullable(sizeDto.getColor());
                Long quantity = sizeDto.getQuantity() != null ? sizeDto.getQuantity() : 0L;

                SizeProduct existingSize = currentSizes.stream()
                        .filter(s -> isSameVariant(s, cleanName, cleanColor))
                        .findFirst()
                        .orElse(null);

                if (existingSize != null) {
                    existingSize.setTotal(quantity);
                    sizeProductRepository.save(existingSize);
                    retainedIds.add(existingSize.getId());
                } else {
                    SizeProduct newSize = SizeProduct.builder()
                            .product(p)
                            .sizeName(cleanName)
                            .color(cleanColor)
                            .total(quantity)
                            .build();
                    SizeProduct savedSize = sizeProductRepository.save(newSize);
                    retainedIds.add(savedSize.getId());
                }
            }

            for (SizeProduct oldSize : currentSizes) {
                if (!retainedIds.contains(oldSize.getId())) {
                    try {
                        sizeProductRepository.delete(oldSize);
                    } catch (Exception e) {
                        oldSize.setTotal(0L);
                        sizeProductRepository.save(oldSize);
                    }
                }
            }
            p.setSizeProducts(sizeProductRepository.findByProductId(id));
        }

        Product saved = productRepository.save(p);
        log.info("💾 Product saved with ID: {}", saved.getId());

        if (dto.getKeptImages() != null) {
            List<ProductImage> currentImages = productImageRepository.findByProductId(id);
            List<String> keptImages = dto.getKeptImages();

            log.info("🔍 ===== KIỂM TRA XÓA ẢNH =====");
            log.info("📥 keptImages nhận từ frontend: {}", keptImages);

            for (ProductImage image : currentImages) {
                String dbFileName = image.getImageUrl();
                boolean shouldKeep = keptImages.contains(dbFileName);

                if (!shouldKeep) {
                    log.info("🗑️ BẮT ĐẦU XÓA ẢNH: {}", dbFileName);
                    try {
                        fileService.deleteImage(dbFileName);
                    } catch (Exception e) {
                        log.warn("⚠️ Không thể xóa file vật lý: {}", dbFileName);
                    }

                    image.setProduct(null);
                    productImageRepository.delete(image);
                    log.info("✅ Đã xóa khỏi database: {}", dbFileName);
                }
            }
            log.info("🔍 ===== KẾT THÚC XÓA ẢNH =====\n");
        }

        saveGalleryImages(saved, images, dto.getImageColors());

        List<SizeResponse> sizes = convertSize(saved.getSizeProducts());
        ProductResponse response = ProductResponse.from(saved, sizes, true, true);

        List<ProductImage> freshImages = productImageRepository.findByProductId(saved.getId());
        List<String> freshImageUrls = freshImages.stream()
                .map(ProductImage::getImageUrl)
                .toList();

        response.setImages(ImageUrlBuilder.buildUrls(freshImageUrls));
        response.setColorImages(ProductResponse.buildColorImages(freshImages));

        return response;
    }

    private void saveGalleryImages(Product product, List<MultipartFile> images, List<String> imageColors) {
        if (images == null || images.isEmpty()) {
            return;
        }
        for (int i = 0; i < images.size(); i++) {
            MultipartFile f = images.get(i);
            String imgColor = (imageColors != null && i < imageColors.size())
                    ? normalizeNullable(imageColors.get(i))
                    : null;
            String filename = safeUpload(f);
            productImageRepository.save(
                    ProductImage.builder()
                            .product(product)
                            .imageUrl(filename)
                            .color(imgColor)
                            .build()
            );
        }
    }

    @Override
    @Transactional
    // Xoa mem san pham (active = false); chan xoa neu SP dang nam trong don hang
    public void deleteProduct(long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND));

        long activeOrders = orderDetailRepository.countActiveOrdersByProductId(id);
        if (activeOrders > 0) {
            throw new AppException(
                    ErrorCode.OPERATION_NOT_ALLOWED,
                    localizationUtils.getMessage("product.error.has_orders_delete")
            );
        }

        List<ProductImage> imgs = productImageRepository.findByProductId(id);
        for (ProductImage img : imgs) {
            fileService.deleteImage(img.getImageUrl()); // Goi FileServiceImpl.deleteImage() dong 149
        }

        product.setActive(false);
        productRepository.save(product);
    }

    @Override
    // Lay chi tiet 1 san pham (Admin xem duoc gia von/SP an; User chi xem SP dang active)
    public ProductResponse getProductDetail(long productId) {
        boolean isAdmin = SecurityUtils.isAdmin(); // Goi SecurityUtils.isAdmin() o utils/SecurityUtils.java dong 9

        Product product;

        if (isAdmin) {
            product = productRepository.getProductDetailAdmin(productId)
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND));
        } else {
            product = productRepository.getProductDetailUser(productId)
                    .orElseThrow(() -> new AppException(ErrorCode.DATA_NOT_FOUND));
        }

        List<SizeResponse> sizes = convertSize(sizeProductRepository.findByProductId(productId)); // Goi convertSize() dong 458

        return ProductResponse.from(product, sizes, isAdmin, true);
    }


    @Override
    // Tim kiem & loc san pham theo tu khoa, danh muc, khoang gia (co phan trang)
    public Page<ProductResponse> searchProducts(String keyword, Long categoryId,
                                                Double minPrice, Double maxPrice,
                                                Boolean active,
                                                Pageable pageable) {

        boolean isAdmin = SecurityUtils.isAdmin();

        Page<Product> page;

        if (isAdmin) {
            page = productRepository.searchProductsAdmin(
                    getVal(keyword),
                    getVal(categoryId),
                    getVal(minPrice),
                    getVal(maxPrice),
                    active,
                    pageable
            );
        } else {
            page = productRepository.searchProductsUser(
                    getVal(keyword),
                    getVal(categoryId),
                    getVal(minPrice),
                    getVal(maxPrice),
                    pageable
            );
        }

        return page.map(p -> ProductResponse.from(p, null, isAdmin, false));
    }

    // Lay danh sach size va ton kho cua 1 san pham theo productId -> goi ham convertSize() o ProductServiceImpl.java (dong 465)
    @Override
    public List<SizeResponse> getSizesByProductId(Long productId) {
        return convertSize(sizeProductRepository.findByProductId(productId));
    }

    // Lay danh sach URL anh chi tiet cua san pham theo productId
    @Override
    public List<String> getImagesByProductId(Long productId) {
        List<ProductImage> list = productImageRepository.findByProductId(productId);

        return list.stream()
                .map(ProductImage::getImageUrl)
                .toList();
    }

    // Lay anh dai dien cac san pham giam gia manh nhat tung danh muc (hien thi trang chu)
    @Override
    public List<TopThumbnailResponse> getTopDiscountThumbnails() {
        List<Product> products = productRepository.findTopDiscountProductsPerCategory();

        return products.stream().map(p -> {

            String badge = "";
            if (p.getPrice() != null && p.getOriginalPrice() != null && p.getPrice() > p.getOriginalPrice()) {
                int percent = (int) Math.round((p.getPrice() - p.getOriginalPrice()) / p.getPrice() * 100);
                badge = "-" + Math.min(percent, 99) + "%";
            }

            String fullUrl = ImageUrlBuilder.buildUrl(p.getThumbnail());

            return TopThumbnailResponse.builder()
                    .id(p.getId())
                    .name(p.getName())
                    .thumbnailUrl(fullUrl)
                    .discountBadge(badge)
                    .categoryName(p.getCategory() != null ? p.getCategory().getName() : "")
                    .build();
        }).toList();
    }

    private String getVal(Long v) {
        return (v == null || v == 0) ? "ALL" : v.toString();
    }

    private String getVal(Double v) {
        return (v == null || v == 0) ? "ALL" : v.toString();

    }
    private String getVal(String v) {
        return (v == null || v.isBlank() || v.equals("ALL")) ? "ALL" : v;
    }


    private String normalizeNullable(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return value.trim();
    }

    private boolean isSameVariant(SizeProduct existing, String sizeName, String color) {
        if (existing.getSizeName() == null || !existing.getSizeName().equalsIgnoreCase(sizeName)) {
            return false;
        }
        String existingColor = existing.getColor() == null ? "" : existing.getColor().trim();
        String incomingColor = color == null ? "" : color.trim();
        return existingColor.equalsIgnoreCase(incomingColor);
    }

    private List<SizeResponse> convertSize(List<SizeProduct> list) {
        return list.stream()
                .map(SizeResponse::fromSize)
                .toList();
    }
}
