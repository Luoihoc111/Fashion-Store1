package com.project.fashionstore.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdatePaymentStatusDTO {

    @NotNull(message = "Payment status không được để trống")
    @JsonProperty("payment_status")
    private String paymentStatus;
}