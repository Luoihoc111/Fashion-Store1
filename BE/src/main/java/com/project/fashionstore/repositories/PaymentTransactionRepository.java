package com.project.fashionstore.repositories;

import com.project.fashionstore.entity.PaymentTransaction;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByTransactionId(String transactionId);

    Optional<PaymentTransaction> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<PaymentTransaction> findByExternalTransactionId(String externalTransactionId);

    List<PaymentTransaction> findByOrderId(Long orderId);

    List<PaymentTransaction> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    Optional<PaymentTransaction> findByOrderIdAndGatewayTypeAndStatus(
            Long orderId,
            GatewayType gatewayType,
            TransactionStatus status
    );

    @Query("SELECT pt FROM PaymentTransaction pt WHERE pt.order.id = :orderId " +
            "AND pt.status = :status ORDER BY pt.createdAt DESC")
    List<PaymentTransaction> findByOrderAndStatus(
            @Param("orderId") Long orderId,
            @Param("status") TransactionStatus status
    );

    @Query("SELECT pt FROM PaymentTransaction pt WHERE pt.order.user.id = :userId " +
            "ORDER BY pt.createdAt DESC")
    List<PaymentTransaction> findByUserId(@Param("userId") Long userId);

    @Query("SELECT pt FROM PaymentTransaction pt WHERE pt.status = :status " +
            "AND pt.expiredAt < CURRENT_TIMESTAMP")
    List<PaymentTransaction> findExpiredTransactionsByStatus(
            @Param("status") TransactionStatus status
    );

    List<PaymentTransaction> findByOrderIdAndStatus(Long orderId, TransactionStatus status);
}