package com.project.fashionstore.responses;

import com.project.fashionstore.utils.ImageUrlBuilder;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductRevenueResponse {
    private Long productId;
    private String productName;
    private String thumbnail;
    private Long totalQuantitySold;
    private Double totalRevenue;
    private Double totalCost;
    private Double totalProfit;

}