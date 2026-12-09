package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.SizeProduct;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SizeProductRepository extends JpaRepository<SizeProduct, Long> {

    List<SizeProduct> findByProductId(Long productId);

    void deleteByProductId(Long productId);
    Optional<SizeProduct> findByProductIdAndSizeName(Long productId, String sizeName);

    @Modifying
    @Transactional
    @Query(value = "UPDATE size_product sp SET sp.total = sp.total - :quantity " +
            "WHERE sp.product_id = :productId " +
            "AND (:isAll = true OR sp.size_name = :sizeName)", nativeQuery = true)
    int updateStock(
            @Param("quantity") Integer quantity,
            @Param("productId") Long productId,
            @Param("isAll") boolean isAll,
            @Param("sizeName") String sizeName
    );

    @Query(value = "SELECT * FROM size_product sp " +
            "WHERE sp.product_id = :productId " +
            "AND (:isAll = true OR sp.size_name = :sizeName)", nativeQuery = true)
    List<SizeProduct> checkAvailableStock(
            @Param("productId") Long productId,
            @Param("isAll") boolean isAll,
            @Param("sizeName") String sizeName
    );

    @Modifying
    @Transactional
    @Query(value = "UPDATE size_product sp SET sp.total = sp.total - :quantity " +
            "WHERE sp.id = :sizeProductId", nativeQuery = true)
    int decreaseStock(
            @Param("quantity") int quantity,
            @Param("sizeProductId") Long sizeProductId
    );

    @Modifying
    @Transactional
    @Query(value = "UPDATE size_product sp SET sp.total = sp.total + :quantity " +
            "WHERE sp.id = :sizeProductId", nativeQuery = true)
    void increaseStock(
            @Param("quantity") int quantity,
            @Param("sizeProductId") Long sizeProductId
    );
}