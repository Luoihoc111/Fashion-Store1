package com.project.fashionstore.dtos;

import com.project.fashionstore.enums.Gender;
import com.project.fashionstore.enums.ProductType;
import lombok.*;
import jakarta.validation.constraints.*;
import java.util.List;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductDTO {
    @NotBlank(message = "Title is required")
    @Size(min = 3, max = 200, message = "Name must be between 3 and 200 characters")
    private String name;

    @Min(value = 0, message = "Price must be greater than or equal to 0")
    @Max(value = 10000000, message = "Price must be less than or equal to 10,000,000")
    private Double price;

    private String description;

    private Long categoryId;

    private Double cost;

    private Double weight;

    private Double originalPrice;

    private List<Long> couponIds;

    private List<ProductSizeDTO> sizeQuantities;

    private Boolean active;

    private List<String> keptImages;

    // ===================== FASHION FIELDS =====================

    /** Loại sản phẩm: SHOES, CLOTHING */
    private ProductType productType;

    /** Giới tính: MALE, FEMALE, UNISEX, KIDS */
    private Gender gender;

    /** Màu sắc (ví dụ: "Đen, Trắng") */
    private String color;

    /** Chất liệu (ví dụ: "Cotton 100%") */
    private String material;

    /** Thương hiệu */
    private String brand;

    /** Phân loại chi tiết trong danh mục (ví dụ: "Áo Thun", "Quần Short", "Giày Chạy bộ") */
    private String subCategory;

    /** Link ảnh đại diện trực tiếp (khi không upload file Multipart) */
    private String thumbnailUrl;

    /** Màu tương ứng từng ảnh upload trong trường images */
    private List<String> imageColors;

    public List<String> getKeptImages() {
        return keptImages;
    }

    public void setKeptImages(List<String> keptImages) {
        this.keptImages = keptImages;
    }
}
