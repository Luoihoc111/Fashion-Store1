package com.project.fashionstore.services;

import com.project.fashionstore.responses.MonthlyRevenueResponse;
import com.project.fashionstore.responses.RevenueReportResponse;

import java.io.IOException;
import java.util.List;

public interface RevenueService {

    RevenueReportResponse getProductRevenueStats(
            int page,
            int limit,
            String start,
            String end,
            Long categoryId
    );

    List<MonthlyRevenueResponse> getRevenueChartData(
            String start,
            String end,
            Long categoryId
    );

    byte[] exportProductRevenueExcel(
            String start,
            String end,
            Long categoryId
    ) throws IOException;
}
