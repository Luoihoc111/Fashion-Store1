package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsByName(String name);
    Page<Product> findAll(Pageable pageable);

    boolean existsByNameAndActiveTrue(String name);

    boolean existsByNameAndIdNotAndActiveTrue(String name, Long id);

    @Query("""
        SELECT DISTINCT p FROM Product p 
        LEFT JOIN FETCH p.category
        LEFT JOIN FETCH p.coupons
        WHERE p.active = TRUE
            AND (:categoryId = 'ALL' OR p.category.id = CAST(:categoryId AS long))
            AND (:minPrice = 'ALL' OR p.price >= CAST(:minPrice AS double))
            AND (:maxPrice = 'ALL' OR p.price <= CAST(:maxPrice AS double))
            AND (
                :keyword = 'ALL'
                OR (
                    LOWER(p.name) LIKE LOWER(CONCAT(:keyword, '%'))
                    OR LOWER(p.name) LIKE LOWER(CONCAT('% ', :keyword, '%'))
                )
                OR (
                    LOWER(p.description) LIKE LOWER(CONCAT(:keyword, '%'))
                    OR LOWER(p.description) LIKE LOWER(CONCAT('% ', :keyword, '%'))
                )
                OR (
                    p.brand IS NOT NULL AND LOWER(p.brand) LIKE LOWER(CONCAT('%', :keyword, '%'))
                )
                OR (
                    p.subCategory IS NOT NULL AND LOWER(p.subCategory) LIKE LOWER(CONCAT('%', :keyword, '%'))
                )
            )
    """)
    Page<Product> searchProductsUser(
            @Param("keyword") String keyword,
            @Param("categoryId") String categoryId,
            @Param("minPrice") String minPrice,
            @Param("maxPrice") String maxPrice,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT p FROM Product p 
        LEFT JOIN FETCH p.category
        LEFT JOIN FETCH p.coupons
        WHERE 
            (
                :keyword = 'ALL' 
                OR LOWER(p.name) LIKE LOWER(CONCAT(:keyword, '%'))
                OR LOWER(p.name) LIKE LOWER(CONCAT('% ', :keyword, '%'))
            )
            AND (:categoryId = 'ALL' OR p.category.id = CAST(:categoryId AS long)) 
            AND (:minPrice = 'ALL' OR p.price >= CAST(:minPrice AS double)) 
            AND (:maxPrice = 'ALL' OR p.price <= CAST(:maxPrice AS double)) 
            AND (:active IS NULL OR p.active = :active)
    """)
    Page<Product> searchProductsAdmin(
            @Param("keyword") String keyword,
            @Param("categoryId") String categoryId,
            @Param("minPrice") String minPrice,
            @Param("maxPrice") String maxPrice,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Query("""
        SELECT p FROM Product p
        LEFT JOIN FETCH p.category
        LEFT JOIN FETCH p.coupons
        WHERE p.id = :id
    """)
    Optional<Product> getProductDetailAdmin(Long id);

    @Query("""
        SELECT p FROM Product p
        LEFT JOIN FETCH p.category
        LEFT JOIN FETCH p.coupons
        WHERE p.id = :id AND p.active = TRUE
    """)
    Optional<Product> getProductDetailUser(Long id);

    @Query(value = """
    SELECT t.* FROM (
        SELECT p.*,
        ROW_NUMBER() OVER (
            PARTITION BY p.category_id 
            ORDER BY ((p.price - p.original_price) / p.price) DESC
        ) as rn
        FROM products p
        WHERE p.active = 1 
        AND p.price > p.original_price 
    ) t
    WHERE t.rn = 1
""", nativeQuery = true)
    List<Product> findTopDiscountProductsPerCategory();

    @Query("SELECT p FROM Product p WHERE p.id IN :productIds")
    List<Product> findProductsByIds(@Param("productIds") List<Long> productIds);
}