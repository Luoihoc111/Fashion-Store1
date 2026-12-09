package com.project.fashionstore.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.project.fashionstore.base.BaseEntity;
import com.project.fashionstore.enums.Gender;
import com.project.fashionstore.enums.ProductType;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cost")
    private Double cost;

    @Column(name = "name")
    private String name;

    @Column(name = "price")
    private Double price;

    @Column(name = "weight")
    private Double weight;

    @Column(name = "thumbnail", length = 300)
    private String thumbnail;

    @Column(name = "description", columnDefinition = "LONGTEXT")
    private String description;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ProductImage> productImages;

    @Column(name = "original_price")
    private Double originalPrice;

    @OneToMany(mappedBy = "product", fetch = FetchType.LAZY)
    @JsonIgnoreProperties("product")
    @Builder.Default
    private List<Coupon> coupons = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<SizeProduct> sizeProducts;

    @Column(
            name = "active",
            nullable = false,
            columnDefinition = "BOOLEAN DEFAULT true"
    )
    @Builder.Default
    private Boolean active = true;

    // ===================== FASHION FIELDS =====================

    /**
     * Loại sản phẩm thời trang: SHOES, CLOTHING.
     * Dùng để xác định hệ thống size phù hợp trên frontend.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", length = 30)
    private ProductType productType;

    /**
     * Giới tính phù hợp: MALE, FEMALE, UNISEX, KIDS.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10)
    private Gender gender;

    /**
     * Màu sắc sản phẩm (ví dụ: "Đen", "Trắng", "Navy Blue").
     * Nhiều màu ngăn cách bởi dấu phẩy nếu có nhiều lựa chọn.
     */
    @Column(name = "color", length = 200)
    private String color;

    /**
     * Chất liệu (ví dụ: "Cotton 100%", "Da thật", "Polyester", "Linen").
     */
    @Column(name = "material", length = 200)
    private String material;

    /**
     * Thương hiệu sản phẩm (ví dụ: "Nike", "Zara", "Local Brand").
     */
    @Column(name = "brand", length = 100)
    private String brand;

    /**
     * Phân loại chi tiết trong danh mục (ví dụ: "Áo Thun", "Quần Short", "Giày Chạy bộ").
     */
    @Column(name = "sub_category", length = 100)
    private String subCategory;

    @PrePersist
    protected void onCreate() {
        if (active == null) {
            active = true;
        }
    }
}