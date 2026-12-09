package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.OrderDetail;
import com.project.fashionstore.responses.MonthlyRevenueResponse;
import com.project.fashionstore.responses.ProductRevenueResponse;
import com.project.fashionstore.responses.RevenueAggregateResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {

    List<OrderDetail> findByOrderId(Long orderId);

    @Query("""
        SELECT new com.project.fashionstore.responses.RevenueAggregateResponse(
            SUM(od.numberOfProducts),           
            SUM(od.totalMoney),
            SUM(od.totalcost),
            SUM(od.totalMoney) - SUM(od.totalcost)
        )
        FROM OrderDetail od
        JOIN od.order o
        JOIN od.product p
        WHERE 
            o.active = true
            AND o.status = com.project.fashionstore.enums.OrderStatus.COMPLETED
            AND (:startDate IS NULL OR :endDate IS NULL 
                 OR o.orderDate BETWEEN :startDate AND :endDate)
            AND (:categoryId IS NULL OR :categoryId = 0 
                 OR p.category.id = :categoryId)
    """)
    RevenueAggregateResponse getRevenueAggregate(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId);

    @Query("""
        SELECT new com.project.fashionstore.responses.ProductRevenueResponse(
            p.id,
            p.name,
            p.thumbnail,
            SUM(od.numberOfProducts),
            SUM(od.totalMoney),
            SUM(od.totalcost),
            SUM(od.totalMoney) - SUM(od.totalcost)
        )
        FROM OrderDetail od
        JOIN od.product p
        JOIN od.order o
        WHERE 
            o.active = true
            AND o.status = com.project.fashionstore.enums.OrderStatus.COMPLETED
            AND (:startDate IS NULL OR :endDate IS NULL 
                 OR o.orderDate BETWEEN :startDate AND :endDate)
            AND (:categoryId IS NULL OR :categoryId = 0 
                 OR p.category.id = :categoryId)
        GROUP BY p.id, p.name, p.thumbnail
        ORDER BY SUM(od.totalMoney) DESC
    """)
    Page<ProductRevenueResponse> getProductRevenue(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId,
            Pageable pageable);

    @Query("""
        SELECT new com.project.fashionstore.responses.MonthlyRevenueResponse(
            MONTH(o.orderDate),
            SUM(od.totalMoney) - SUM(od.totalcost)  
        )
        FROM OrderDetail od
        JOIN od.order o
        JOIN od.product p
        WHERE 
            o.active = true
            AND o.status = com.project.fashionstore.enums.OrderStatus.COMPLETED
            AND (:startDate IS NULL OR :endDate IS NULL 
                 OR o.orderDate BETWEEN :startDate AND :endDate)
            AND (:categoryId IS NULL OR :categoryId = 0 
                 OR p.category.id = :categoryId)
        GROUP BY MONTH(o.orderDate)
        ORDER BY MONTH(o.orderDate)
    """)
    List<MonthlyRevenueResponse> getRevenueByMonth(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId
    );

    @Query("""
    SELECT COUNT(od)
    FROM OrderDetail od
    JOIN od.order o
    WHERE od.product.id = :productId
      AND o.active = true
""")
    long countActiveOrdersByProductId(@Param("productId") Long productId);

}