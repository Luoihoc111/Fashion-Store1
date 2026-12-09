package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.fashionstore.enums.PaymentStatus;
import com.project.fashionstore.enums.TransactionStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VnPayReturnResponse {

    @JsonProperty("order_id")
    private Long orderId;

    @JsonProperty("transaction_id")
    private String transactionId;

    @JsonProperty("gateway_transaction_id")
    private String gatewayTransactionId;

    @JsonProperty("bank_code")
    private String bankCode;

    @JsonProperty("bank_tran_no")
    private String bankTranNo;

    @JsonProperty("card_type")
    private String cardType;

    @JsonProperty("amount")
    private Long amount;

    @JsonProperty("response_code")
    private String responseCode;

    @JsonProperty("transaction_status")
    private TransactionStatus transactionStatus;

    @JsonProperty("payment_status")
    private PaymentStatus paymentStatus;

    @JsonProperty("message")
    private String message;

    @JsonProperty("pay_date")
    private String payDate;

    @JsonProperty("paid_at")
    private LocalDateTime paidAt;
}

