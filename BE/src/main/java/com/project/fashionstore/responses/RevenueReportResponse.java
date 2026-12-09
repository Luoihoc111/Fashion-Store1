package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import org.springframework.data.domain.Page;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RevenueReportResponse {

    private Page<ProductRevenueResponse> products;

    @JsonProperty("grand_total_quantity")
    private Long grandTotalQuantity;

    @JsonProperty("grand_total_revenue")
    private Double grandTotalRevenue;

    @JsonProperty("grand_total_cost")
    private Double grandTotalCost;

    @JsonProperty("grand_total_profit")
    private Double grandTotalProfit;
}
