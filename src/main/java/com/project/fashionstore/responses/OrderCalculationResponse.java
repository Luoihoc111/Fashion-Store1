package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderCalculationResponse {

    @JsonProperty("sub_total")
    private Double subTotal;

    @JsonProperty("product_discount")
    private Double productDiscount;

    @JsonProperty("global_discount")
    private Double globalDiscount;

    @JsonProperty("total_money")
    private Double totalMoney;

    @JsonProperty("coupon_code")
    private String couponCode;

    @JsonProperty("order_details")
    private List<OrderDetailResponse> orderDetails;
}