package com.project.fashionstore.responses;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RevenueAggregateResponse {
    private Long totalQuantity;
    private Double totalRevenue;
    private Double totalCost;
    private Double totalProfit;

    public RevenueAggregateResponse(
            Long totalQuantity,
            Double totalRevenue,
            Double totalCost,
            Double totalProfit
    ) {
        this.totalQuantity = totalQuantity != null ? totalQuantity : 0L;
        this.totalRevenue = totalRevenue != null ? totalRevenue : 0.0;
        this.totalCost = totalCost != null ? totalCost : 0.0;
        this.totalProfit = totalProfit != null ? totalProfit : 0.0;
    }
}