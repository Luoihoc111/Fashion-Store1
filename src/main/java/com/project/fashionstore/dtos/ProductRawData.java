package com.project.fashionstore.dtos;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class ProductRawData {
    private int rowIndex;
    private String name;
    private double price;
    private double cost;
    private String description;
    private double weight;
    private String categoryName;
    // Đã xóa typesProducts
    private double originalPrice;
    private String quantityString;
    private List<ImageInfo> imagesInRow;

    @Data
    @Builder
    public static class ImageInfo {
        private int colIndex;
        private byte[] imageData;
    }
}