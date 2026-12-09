package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.enums.GatewayType;
import com.project.fashionstore.enums.TransactionStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VnPayPaymentResponse {

    @JsonProperty("order_id")
    private Long orderId;

    @JsonProperty("transaction_id")
    private String transactionId;

    @JsonProperty("payment_url")
    private String paymentUrl;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("currency")
    private String currency;

    @JsonProperty("gateway")
    private GatewayType gateway;

    @JsonProperty("status")
    private TransactionStatus status;

    @JsonProperty("expired_at")
    private LocalDateTime expiredAt;
}

