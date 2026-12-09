package com.project.fashionstore.responses;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@NoArgsConstructor
@Builder
public class MonthlyRevenueResponse {
    private Integer month;

    @JsonProperty("profit")
    private Double profit;

    public MonthlyRevenueResponse(Integer month, Double profit) {
        this.month = month;
        this.profit = profit != null ? profit : 0.0;
    }
}