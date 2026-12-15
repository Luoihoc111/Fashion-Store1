package com.project.fashionstore.utils;

import java.util.List;
import java.util.stream.Collectors;

public class ImageUrlBuilder {
    private static final String BASE_PATH = "/api/v1/products/public/images/";

    // Chuyen ten file anh (hoac URL Cloudinary) thanh duong dan day du de FE hien thi
    public static String buildUrl(String filename) {
        if (filename == null || filename.isBlank()) {
            return null;
        }

        // Neu da la URL day du (http/https/api/base64) thi giu nguyen khong ghep them prefix
        if (filename.startsWith("http://")
                || filename.startsWith("https://")
                || filename.startsWith("/api/")
                || filename.startsWith("data:image/")) {
            return filename;
        }

        // Neu ten file chua co duoi mo rong thi mac dinh ghep .jpg
        if (!filename.contains(".")) {
            return BASE_PATH + filename + ".jpg";
        }

        // Ghep duong dan API tai anh cong khai phia truoc ten file UUID
        return BASE_PATH + filename;
    }

    // Chuyen ca danh sach ten file anh thanh danh sach URL bang cach goi buildUrl() (dong 10)
    public static List<String> buildUrls(List<String> filenames) {
        if (filenames == null || filenames.isEmpty()) {
            return null;
        }
        return filenames.stream()
                .map(ImageUrlBuilder::buildUrl) // Goi ham buildUrl() o ImageUrlBuilder.java (dong 10)
                .collect(Collectors.toList());
    }
}