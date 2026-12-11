package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.base.BaseResponse;
import com.project.fashionstore.entity.Product;
import com.project.fashionstore.entity.ProductImage;
import com.project.fashionstore.entity.SizeProduct;
import com.project.fashionstore.enums.Gender;
import com.project.fashionstore.enums.ProductType;
import com.project.fashionstore.utils.ImageUrlBuilder;
import lombok.*;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class ProductResponse extends BaseResponse {

    private Long id;
    private String name;
    private String thumbnail;
    private String description;
    private Double weight;
    private Double cost;

    @JsonProperty("display_price")
    private Double displayPrice;

    private Double price;

    @JsonProperty("discount_badge")
    private String discountBadge;

    @JsonProperty("special_offer")
    private Boolean specialOffer;

    @JsonProperty("in_stock")
    private Boolean inStock;

    @JsonProperty("images")
    private List<String> images;

    @JsonProperty("color_images")
    private List<ImageItem> colorImages;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ImageItem {
        private String url;
        private String color;
    }

    public static List<ImageItem> buildColorImages(List<ProductImage> productImages) {
        if (productImages == null || productImages.isEmpty()) {
            return null;
        }
        return productImages.stream()
                .map(pi -> ImageItem.builder()
                        .url(ImageUrlBuilder.buildUrl(pi.getImageUrl()))
                        .color(pi.getColor())
                        .build())
                .collect(Collectors.toList());
    }

    @JsonProperty("category_name")
    private String categoryName;

    @JsonProperty("category_id")
    private Long categoryId;

    @JsonProperty("sizes")
    private List<SizeResponse> sizes;

    @JsonProperty("total_stock")
    private Long totalStock;

    @JsonProperty("active")
    private Boolean active;

    @JsonProperty("discount_amount")
    private Double discountAmount;

    @JsonProperty("is_percent")
    private Boolean isPercent;

    // ===================== FASHION FIELDS =====================

    @JsonProperty("product_type")
    private ProductType productType;

    @JsonProperty("gender")
    private Gender gender;

    @JsonProperty("color")
    private String color;

    @JsonProperty("material")
    private String material;

    @JsonProperty("brand")
    private String brand;

    @JsonProperty("sub_category")
    private String subCategory;


    public static ProductResponse from(Product p, List<SizeResponse> sizes, boolean isAdmin, boolean isDetail) {

        String thumbnailUrl = ImageUrlBuilder.buildUrl(p.getThumbnail());

        ProductResponse pr = ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .thumbnail(thumbnailUrl)
                .displayPrice(p.getOriginalPrice())
                .price(p.getPrice())
                .productType(p.getProductType())
                .gender(p.getGender())
                .color(p.getColor())
                .material(p.getMaterial())
                .brand(p.getBrand())
                .subCategory(p.getSubCategory())
                .build();
        pr.setCreatedAt(p.getCreatedAt());
        pr.setUpdatedAt(p.getUpdatedAt());

        List<String> imageUrls = null;
        List<ImageItem> colorImageItems = null;
        if (p.getProductImages() != null && !p.getProductImages().isEmpty()) {
            List<String> filenames = p.getProductImages().stream()
                    .map(ProductImage::getImageUrl)
                    .collect(Collectors.toList());
            imageUrls = ImageUrlBuilder.buildUrls(filenames);
            colorImageItems = buildColorImages(p.getProductImages());
        }

        if (!isAdmin && !isDetail) {
            pr.setDescription(p.getDescription());
            if (p.getCategory() != null) {
                pr.setCategoryName(p.getCategory().getName());
                pr.setCategoryId(p.getCategory().getId());
            }
            applyDiscount(p, pr);
            return pr;
        }

        if (isAdmin && !isDetail) {
            pr.setDescription(p.getDescription());
            pr.setWeight(p.getWeight());
            pr.setCost(p.getCost());
            pr.setActive(p.getActive());

            if (p.getCategory() != null) {
                pr.setCategoryName(p.getCategory().getName());
                pr.setCategoryId(p.getCategory().getId());
            }

            long stock = p.getSizeProducts() == null ? 0 :
                    p.getSizeProducts().stream()
                            .map(SizeProduct::getTotal)
                            .filter(Objects::nonNull)
                            .mapToLong(Long::longValue)
                            .sum();

            pr.setTotalStock(stock);
            pr.setInStock(stock > 0);

            return pr;
        }

        pr.setDescription(p.getDescription());
        pr.setWeight(p.getWeight());

        if (p.getCategory() != null) {
            pr.setCategoryId(p.getCategory().getId());
            pr.setCategoryName(p.getCategory().getName());
        }

        if (isAdmin) {
            pr.setActive(p.getActive());
            pr.setCost(p.getCost());
        }

        pr.setSizes(sizes);

        long stock = calcStock(sizes);
        pr.setTotalStock(stock);
        pr.setInStock(stock > 0);

        pr.setImages(imageUrls);
        pr.setColorImages(colorImageItems);

        if (!isAdmin) {
            applyDiscount(p, pr);
        }

        return pr;
    }

    public static void applyDiscount(Product p, ProductResponse pr) {
        if (p.getPrice() != null && p.getOriginalPrice() != null && p.getPrice() > p.getOriginalPrice()) {
            int percent = (int) Math.round((p.getPrice() - p.getOriginalPrice()) / p.getPrice() * 100);
            pr.setDiscountBadge("-" + Math.min(percent, 99) + "%");
            pr.setSpecialOffer(true);
        } else {
            pr.setSpecialOffer(false);
        }
    }

    public static long calcStock(List<SizeResponse> sizes) {
        if (sizes == null) return 0;
        return sizes.stream()
                .map(SizeResponse::getTotal)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
    }
}