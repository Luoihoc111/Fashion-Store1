package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByActiveTrue();

    Page<Category> findByActiveTrue(Pageable pageable);

    @Query("SELECT c FROM Category c WHERE " +
            "(:keyword = 'ALL' OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT('% ', :keyword, '%'))) " +
            "AND (:active IS NULL OR c.active = :active)")
    Page<Category> findByKeywordCustomAdmin(
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Query("SELECT c FROM Category c WHERE " +
            "c.active = TRUE AND " +
            "(:keyword = 'ALL' OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "   LOWER(c.name) LIKE LOWER(CONCAT('% ', :keyword, '%')))")
    Page<Category> findByKeywordCustomUser(
            @Param("keyword") String keyword,
            Pageable pageable
    );

    boolean existsByNameAndActiveTrue(String name);

    boolean existsByNameAndIdNotAndActiveTrue(String name, Long id);

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE p.category.id = :categoryId AND p.active = true")
    boolean existsActiveProductsByCategoryId(@Param("categoryId") Long categoryId);
}