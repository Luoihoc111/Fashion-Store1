package com.project.fashionstore.utils;

import com.project.fashionstore.dtos.ProductRawData;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Component
public class ExcelHelper {

    // Doc file Excel (.xlsx) admin tai len, tach tung dong va anh nhung trong sheet thanh List<ProductRawData>
    public List<ProductRawData> parseExcel(MultipartFile file) throws IOException {
        List<ProductRawData> rawDataList = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            // 1. Tai Map anh nam trong tung dong (goi getImagesFromSheet() o ExcelHelper.java dong 56)
            Map<Integer, List<ProductRawData.ImageInfo>> rowImagesMap = getImagesFromSheet(sheet);

            // 2. Đọc dữ liệu từng dòng (bo qua dong 0 la tieu de cot)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                // Doc ten san pham o cot 0 (goi getCellValueAsString() o ExcelHelper.java dong 82)
                String productName = getCellValueAsString(row.getCell(0));
                if (productName.isBlank()) continue;

                List<ProductRawData.ImageInfo> imagesInRow = rowImagesMap.getOrDefault(i, new ArrayList<>());

                // Dong goi du lieu tho cua 1 dong Excel vao ProductRawData
                rawDataList.add(ProductRawData.builder()
                        .rowIndex(i)
                        .name(productName) // Cột 0
                        .price(getCellValueAsNumeric(row.getCell(1))) // Cột 1 (goi getCellValueAsNumeric() dong 91)
                        .cost(getCellValueAsNumeric(row.getCell(2))) // Cột 2
                        .description(getCellValueAsString(row.getCell(3))) // Cột 3
                        // Cột 4 là Thumbnail (xử lý ở phần ảnh)
                        .weight(getCellValueAsNumeric(row.getCell(5))) // Cột 5
                        .categoryName(getCellValueAsString(row.getCell(6))) // Cột 6
                        // --- Cột 7 (typesProducts) ĐÃ BỊ XÓA ---
                        // Nên Original Price lùi về Cột 7 (trước là 8)
                        .originalPrice(getCellValueAsNumeric(row.getCell(7)))
                        // Quantity lùi về Cột 8 (trước là 9)
                        .quantityString(getCellValueAsString(row.getCell(8)))
                        .imagesInRow(imagesInRow)
                        .build());
            }
        }
        return rawDataList;
    }

    private Map<Integer, List<ProductRawData.ImageInfo>> getImagesFromSheet(Sheet sheet) {
        Map<Integer, List<ProductRawData.ImageInfo>> map = new HashMap<>();
        Drawing<?> drawing = sheet.getDrawingPatriarch();
        if (drawing instanceof XSSFDrawing) {
            XSSFDrawing xssfDrawing = (XSSFDrawing) drawing;
            for (XSSFShape shape : xssfDrawing.getShapes()) {
                if (shape instanceof XSSFPicture) {
                    XSSFPicture picture = (XSSFPicture) shape;
                    XSSFClientAnchor anchor = picture.getClientAnchor();

                    // Lấy vị trí dòng và cột của ảnh
                    int row = anchor.getRow1();
                    int col = anchor.getCol1();

                    map.computeIfAbsent(row, k -> new ArrayList<>())
                            .add(ProductRawData.ImageInfo.builder()
                                    .colIndex(col)
                                    .imageData(picture.getPictureData().getData())
                                    .build());
                }
            }
        }
        return map;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> "";
        };
    }

    private double getCellValueAsNumeric(Cell cell) {
        if (cell == null) return 0;
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        } else if (cell.getCellType() == CellType.STRING) {
            try { return Double.parseDouble(cell.getStringCellValue().trim()); }
            catch (NumberFormatException e) { return 0; }
        }
        return 0;
    }
}