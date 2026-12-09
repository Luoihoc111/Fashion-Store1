package com.project.fashionstore.entity;

import com.project.fashionstore.base.BaseEntity;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.TransactionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentTransaction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_method_id")
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "gateway_type", length = 20, nullable = false)
    private GatewayType gatewayType;

    @Column(name = "transaction_id", length = 100, unique = true, nullable = false)
    private String transactionId;

    @Column(name = "gateway_transaction_id", length = 100, unique = true)
    private String gatewayTransactionId;

    @Column(name = "external_transaction_id", length = 100)
    private String externalTransactionId;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "currency", length = 10)
    private String currency;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private TransactionStatus status;

    @Column(name = "response_code")
    private String responseCode;

    @Column(name = "response_message", length = 500)
    private String responseMessage;

    @Column(name = "request_data", columnDefinition = "TEXT")
    private String requestData;

    @Column(name = "response_data", columnDefinition = "TEXT")
    private String responseData;

    @Column(name = "payment_url", length = 1000)
    private String paymentUrl;

    @Column(name = "return_url", length = 500)
    private String returnUrl;

    @Column(name = "callback_url", length = 500)
    private String callbackUrl;

    @Column(name = "signature", length = 500)
    private String signature;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.transactionId == null) {
            this.transactionId = generateTransactionId();
        }

        if (this.status == null) {
            this.status = TransactionStatus.PENDING;
        }

        if (this.createdAt == null) {
            this.createdAt = now;
        }

        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
    }

    @PreUpdate
    protected void onTransactionUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    private String generateTransactionId() {
        return "TXN_" + System.currentTimeMillis() + "_" +
                (int)(Math.random() * 10000);
    }
}