package com.project.fashionstore.services.impl;

import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.OrderDetailRepository;
import com.project.fashionstore.responses.MonthlyRevenueResponse;
import com.project.fashionstore.responses.ProductRevenueResponse;
import com.project.fashionstore.responses.RevenueAggregateResponse;
import com.project.fashionstore.responses.RevenueReportResponse;
import com.project.fashionstore.services.RevenueService;
import com.project.fashionstore.utils.ImageUrlBuilder;
import com.project.fashionstore.utils.LocalizationUtils;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RevenueServiceImpl implements RevenueService {

    private final OrderDetailRepository orderDetailRepository;
    private final LocalizationUtils localizationUtils;

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MM/yyyy");

    private static final LocalDate DEFAULT_START = LocalDate.of(2000, 1, 1);
    private static final LocalDate DEFAULT_END = LocalDate.now();


    // Chuyen chuoi MM/yyyy (vd 01/2026 - 12/2026) thanh khoang ngay LocalDate[batDau, ketThuc]
    private LocalDate[] parseRange(String start, String end) {

        if (start == null || start.isBlank() || end == null || end.isBlank()) {
            return new LocalDate[]{DEFAULT_START, DEFAULT_END};
        }

        try {
            YearMonth s = YearMonth.parse(start.trim(), MONTH_FORMAT);
            YearMonth e = YearMonth.parse(end.trim(), MONTH_FORMAT);

            if (s.isAfter(e)) {
                throw new AppException(ErrorCode.REVENUE_INVALID_RANGE,
                        localizationUtils.getMessage("revenue.error.invalid_date_range"));
            }

            return new LocalDate[]{s.atDay(1), e.atEndOfMonth()};

        } catch (Exception ex) {
            throw new AppException(
                    ErrorCode.REVENUE_INVALID_RANGE,
                    localizationUtils.getMessage("revenue.error.invalid_format")
            );
        }
    }

    @Override
    // Thong ke doanh thu, chi phi, loi nhuan theo tung san pham (co phan trang)
    public RevenueReportResponse getProductRevenueStats(
            int page, int limit, String start, String end, Long categoryId) {

        LocalDate[] range = parseRange(start, end); // Goi parseRange() o RevenueServiceImpl.java (dong 44)
        PageRequest pageable = PageRequest.of(page, limit);

        Page<ProductRevenueResponse> products =
                orderDetailRepository.getProductRevenue(
                        range[0], range[1], categoryId, pageable);

        products.forEach(product -> {
            if (product.getThumbnail() != null) {
                // Chuyen ten anh thanh URL day du (goi ImageUrlBuilder.buildUrl() o ImageUrlBuilder.java dong 10)
                product.setThumbnail(ImageUrlBuilder.buildUrl(product.getThumbnail()));
            }
        });

        RevenueAggregateResponse aggregate =
                orderDetailRepository.getRevenueAggregate(
                        range[0], range[1], categoryId);

        if (products.isEmpty()) {
            throw new AppException(
                    ErrorCode.REVENUE_NO_DATA,
                    localizationUtils.getMessage("revenue.error.no_data"));
        }

        return RevenueReportResponse.builder()
                .products(products)
                .grandTotalQuantity(aggregate.getTotalQuantity())
                .grandTotalRevenue(aggregate.getTotalRevenue())
                .grandTotalCost(aggregate.getTotalCost())
                .grandTotalProfit(aggregate.getTotalProfit())
                .build();
    }


    @Override
    // Lay du lieu doanh thu theo tung thang de ve bieu do tren Dashboard Admin
    public List<MonthlyRevenueResponse> getRevenueChartData(
            String start, String end, Long categoryId) {

        LocalDate[] range = parseRange(start, end); // Goi parseRange() o RevenueServiceImpl.java (dong 44)

        return orderDetailRepository.getRevenueByMonth(
                range[0], range[1], categoryId);
    }

    @Override
    // Xuat bao cao doanh thu san pham ra file Excel (.xlsx) kem anh thu nho cua tung san pham
    public byte[] exportProductRevenueExcel(
            String start, String end, Long categoryId) throws IOException {

        LocalDate[] range = parseRange(start, end); // Goi parseRange() o RevenueServiceImpl.java (dong 44)

        PageRequest unlimited = PageRequest.of(0, Integer.MAX_VALUE);
        List<ProductRevenueResponse> list =
                orderDetailRepository.getProductRevenue(
                        range[0], range[1], categoryId, unlimited
                ).getContent();

        list.forEach(product -> {
            if (product.getThumbnail() != null) {
                product.setThumbnail(ImageUrlBuilder.buildUrl(product.getThumbnail())); // Goi buildUrl() o ImageUrlBuilder.java dong 10
            }
        });

        if (list.isEmpty()) {
            throw new AppException(ErrorCode.REVENUE_NO_DATA,
                    localizationUtils.getMessage("revenue.error.no_data_export"));
        }

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(localizationUtils.getMessage("revenue.excel.header.revenue"));

            String[] columns = {"Hình ảnh", "Tên SP", "Số lượng", "Doanh thu", "Chi phí", "Lợi nhuận"};
            Row header = sheet.createRow(0);

            CellStyle headerStyle = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            sheet.setColumnWidth(0, 4000);
            sheet.setColumnWidth(1, 8000);
            sheet.setColumnWidth(2, 3500);
            sheet.setColumnWidth(3, 4000);
            sheet.setColumnWidth(4, 4000);
            sheet.setColumnWidth(5, 4000);

            long totalQty = 0;
            long totalRev = 0;
            long totalCost = 0;
            long totalProfit = 0;

            int rowNum = 1;
            Drawing<?> drawing = sheet.createDrawingPatriarch();

            for (ProductRevenueResponse r : list) {
                Row row = sheet.createRow(rowNum);

                row.setHeight((short) 1500);

                if (r.getThumbnail() != null) {
                    byte[] imageBytes = downloadImage(r.getThumbnail());
                    if (imageBytes != null) {
                        try {
                            int pictureType;
                            String url = r.getThumbnail().toLowerCase();
                            if (url.endsWith(".jpg") || url.endsWith(".jpeg")) {
                                pictureType = Workbook.PICTURE_TYPE_JPEG;
                            } else if (url.endsWith(".png")) {
                                pictureType = Workbook.PICTURE_TYPE_PNG;
                            } else {
                                pictureType = Workbook.PICTURE_TYPE_PNG;
                            }

                            int pictureIdx = workbook.addPicture(imageBytes, pictureType);

                            ClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();
                            anchor.setCol1(0);
                            anchor.setRow1(rowNum);
                            anchor.setCol2(1);
                            anchor.setRow2(rowNum + 1);

                            Picture picture = drawing.createPicture(anchor, pictureIdx);
                            picture.resize(0.9);
                        } catch (Exception e) {
                            System.err.println("Failed to add image: " + e.getMessage());
                        }
                    }
                }

                row.createCell(1).setCellValue(r.getProductName());

                double qty = Optional.ofNullable(r.getTotalQuantitySold()).orElse(0L);
                double rev = Optional.ofNullable(r.getTotalRevenue()).orElse(0.0);
                double cost = Optional.ofNullable(r.getTotalCost()).orElse(0.0);
                double profit = Optional.ofNullable(r.getTotalProfit()).orElse(0.0);

                totalQty += qty;
                totalRev += rev;
                totalCost += cost;
                totalProfit += profit;

                row.createCell(2).setCellValue(qty);
                row.createCell(3).setCellValue(rev);
                row.createCell(4).setCellValue(cost);
                row.createCell(5).setCellValue(profit);

                rowNum++;
            }

            Row totalRow = sheet.createRow(rowNum + 1);
            totalRow.createCell(1).setCellValue("TỔNG:");
            totalRow.createCell(2).setCellValue(totalQty);
            totalRow.createCell(3).setCellValue(totalRev);
            totalRow.createCell(4).setCellValue(totalCost);
            totalRow.createCell(5).setCellValue(totalProfit);

            workbook.write(out);
            return out.toByteArray();
        }
    }
    private byte[] downloadImage(String imageUrl) {
        try {
            String url = imageUrl;

            if (url != null) {
                if (url.contains("//") && !url.startsWith("http")) {
                    String[] parts = url.split("//");
                    url = parts[parts.length - 1];
                }

                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    if (url.startsWith("/")) {
                        url = "http://localhost:8090" + url;
                    } else {
                        url = "http://localhost:8090/" + url;
                    }
                }
            }

            System.out.println("Downloading image: " + url);
            URL urlObj = new URL(url);

            try (InputStream in = urlObj.openStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
                byte[] result = out.toByteArray();
                System.out.println("✅ Downloaded " + result.length + " bytes");
                return result;
            }
        } catch (Exception e) {
            System.err.println("❌ Failed to download: " + e.getMessage());
            return null;
        }
    }
}
