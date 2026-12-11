package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.Order;
import com.project.fashionstore.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Map;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserId(Long userId);

    Page<Order> findByUserId(Long userId, Pageable pageable);

    @Query("SELECT COUNT(o) > 0 FROM Order o " +
            "JOIN o.orderDetails od " +
            "WHERE o.user.id = :userId " +
            "AND od.product.id = :productId " +
            "AND o.status IN (:statuses)")
    boolean existsPurchasedProductWithStatuses(
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("statuses") List<OrderStatus> statuses
    );

    @Query("SELECT o FROM Order o " +
            "LEFT JOIN o.orderDetails od " +
            "LEFT JOIN od.product p " +
            "LEFT JOIN o.paymentMethod pm " +
            "WHERE (:status IS NULL OR o.status = :status) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(o.fullName) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "     LOWER(o.fullName) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "     LOWER(o.phoneNumber) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "     LOWER(o.phoneNumber) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "     LOWER(p.name) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "     LOWER(p.name) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "     CAST(o.id AS string) LIKE CONCAT(:keyword, '%')) " +
            "ORDER BY " +
            "CASE WHEN o.status = 'PENDING' THEN 0 ELSE 1 END ASC, " +
            "CASE o.status " +
            "   WHEN 'PENDING' THEN 1 " +
            "   WHEN 'PROCESSING' THEN 2 " +
            "   WHEN 'SHIPPED' THEN 3 " +
            "   WHEN 'CANCELLED' THEN 4 " +
            "   WHEN 'COMPLETED' THEN 5 " +
            "   ELSE 6 END ASC, " +

            "o.id DESC")
    Page<Order> searchOrdersForAdmin(
            @Param("status") OrderStatus status,
            @Param("keyword") String keyword,
            Pageable pageable
    );


    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN o.orderDetails od " +
            "LEFT JOIN od.product p " +
            "WHERE o.user.id = :userId " +
            "AND (:status IS NULL OR o.status = :status) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(p.name) LIKE LOWER(CONCAT(:keyword, '%')) OR " +
            "     LOWER(p.name) LIKE LOWER(CONCAT('% ', :keyword, '%')) OR " +
            "     CAST(o.id AS string) LIKE CONCAT(:keyword, '%')) " +
            "ORDER BY CASE o.status " +
            "   WHEN 'PENDING' THEN 1 " +
            "   WHEN 'PROCESSING' THEN 2 " +
            "   WHEN 'SHIPPED' THEN 3 " +
            "   WHEN 'CANCELLED' THEN 4 " +
            "   WHEN 'COMPLETED' THEN 5 " +
            "   ELSE 6 END ASC, " +
            "o.id DESC")
    Page<Order> searchOrdersForUser(
            @Param("userId") Long userId,
            @Param("keyword") String keyword,
            @Param("status") OrderStatus status,
            Pageable pageable
    );

    @Query(value = """
        WITH table_query AS (
             SELECT 
                user_id,
                DATE_FORMAT(order_date, '%Y-%m') AS order_month
              FROM orders
            WHERE orders.status = 'COMPLETED'  
        ),
        first_month_table AS (
            SELECT user_id, MIN(order_month) AS first_order_month
            FROM table_query GROUP BY user_id
        ),
        total_new_user AS (
            SELECT first_order_month AS order_month, COUNT(user_id) AS new_users
            FROM first_month_table GROUP BY first_order_month
        ),
        retention_month AS (
            SELECT user_id, order_month
            FROM table_query GROUP BY user_id, order_month 
        ),
        table1 AS (
            SELECT 
                f.first_order_month AS first_month,
                r.order_month AS retention_month,
                COUNT(r.user_id) AS retain_user,
                TIMESTAMPDIFF(MONTH, 
                              STR_TO_DATE(CONCAT(f.first_order_month, '-01'), '%Y-%m-%d'), 
                              STR_TO_DATE(CONCAT(r.order_month, '-01'), '%Y-%m-%d')
                             ) AS month_no
            FROM retention_month r
            LEFT JOIN first_month_table f ON f.user_id = r.user_id
            GROUP BY f.first_order_month, r.order_month
        )
        SELECT 
            t.first_month,
            t.retention_month,
            t.month_no,
            COALESCE(n.new_users, 0) AS new_users,
            t.retain_user,
            CONCAT(ROUND((t.retain_user / NULLIF(n.new_users, 0)) * 100, 2), '%') AS retention_rate
        FROM table1 t
        LEFT JOIN total_new_user n ON t.first_month = n.order_month
        ORDER BY 1,2;
    """, nativeQuery = true)
    List<Map<String, Object>> getRetentionData();

    @Query(value = """
        WITH query_table AS (
            SELECT
                orders.user_id AS user_id,
                MAX(orders.order_date) AS last_order_date,
                DATEDIFF(CURRENT_DATE, MAX(orders.order_date)) AS recency,
                orders.status AS status
            FROM orders
            LEFT JOIN order_details ON orders.id = order_details.order_id
            WHERE orders.status = 'COMPLETED'
            GROUP BY orders.user_id
        ),
        frequency_table AS (  
            SELECT
                orders.id as order_id,
                orders.user_id AS user_id,
                orders.total_money as total_money,
                COUNT(order_details.order_id) AS frequency
            FROM orders
            JOIN order_details ON orders.id = order_details.order_id
            WHERE orders.status = 'COMPLETED'
            GROUP BY orders.id
            ORDER BY user_id
        ),
        RFM_Table AS (
            SELECT  
                query_table.user_id,
                query_table.last_order_date,
                query_table.recency,
                COUNT(frequency_table.frequency) AS frequency,
                ROUND(SUM(frequency_table.total_money), 2) AS monetary
            FROM query_table
            JOIN frequency_table ON query_table.user_id = frequency_table.user_id
            GROUP BY query_table.user_id, query_table.last_order_date, query_table.recency
            ORDER BY query_table.user_id
        ),
        Percent_Table AS (
            SELECT *,
                ROUND(PERCENT_RANK() OVER (ORDER BY frequency), 2) AS frequency_percent,
                ROUND(PERCENT_RANK() OVER (ORDER BY monetary), 2) AS monetary_percent,
                CASE 
                    WHEN recency BETWEEN 0 AND 100 THEN 3
                    WHEN recency BETWEEN 101 AND 200 THEN 2
                    WHEN recency BETWEEN 201 AND 390 THEN 1
                    ELSE 0 
                END AS recency_rank
            FROM RFM_Table
        ),
        rfm_rank_table AS (
            SELECT *,
                CASE
                    WHEN frequency_percent BETWEEN 0.8 AND 1 THEN 3
                    WHEN frequency_percent BETWEEN 0.5 AND 0.8 THEN 2
                    WHEN frequency_percent BETWEEN 0 AND 0.5 THEN 1
                    ELSE 0 
                END AS frequency_rank,
                CASE
                    WHEN monetary_percent BETWEEN 0.8 AND 1 THEN 3
                    WHEN monetary_percent BETWEEN 0.5 AND 0.8 THEN 2
                    WHEN monetary_percent BETWEEN 0 AND 0.5 THEN 1
                    ELSE 0 
                END AS monetary_rank
            FROM Percent_Table
            ORDER BY user_id
        ),
        rfm_rank_concat AS (
            SELECT *,
                concat(recency_rank, frequency_rank, monetary_rank) as rfm_rank
            FROM rfm_rank_table
        )
        SELECT *, 
            CASE
                WHEN rfm_rank IN ('333', '323', '332') THEN 'VIP'
                WHEN rfm_rank IN ('313', '223') THEN 'VIP, high purchasing'
                WHEN rfm_rank IN ('233', '213') THEN 'VIP but churning/churned'
                WHEN rfm_rank IN ('331', '221') THEN 'Normal'
                WHEN rfm_rank IN ('111', '112') THEN 'Low engagement'
                WHEN rfm_rank IN ('121', '122') THEN 'Moderate engagement'
                WHEN rfm_rank IN ('222') THEN 'High potential'
                WHEN rfm_rank IN ('321', '322') THEN 'Normal-VIP'
                WHEN rfm_rank IN ('311') THEN 'Normal'
                WHEN rfm_rank IN ('133') THEN 'VIP, wholesale import'
                WHEN rfm_rank IN ('113') THEN 'Normal, Much'
                ELSE 'Other' 
            END AS rfm_segment 
        FROM rfm_rank_concat;
    """, nativeQuery = true)
    List<Map<String, Object>> getRfmData();

    @Query("SELECT MONTH(o.orderDate), CAST(SUM(o.totalMoney) AS Long) " +
            "FROM Order o " +
            "WHERE o.active = true " +
            "AND o.status = 'COMPLETED' " +
            "AND YEAR(o.orderDate) = YEAR(CURRENT_DATE) " +
            "GROUP BY MONTH(o.orderDate) " +
            "ORDER BY MONTH(o.orderDate)")
    List<Object[]> getMonthlyRevenue();
}