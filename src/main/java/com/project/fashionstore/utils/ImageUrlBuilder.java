package com.project.fashionstore.utils;

import java.util.List;
import java.util.stream.Collectors;

public class ImageUrlBuilder {
    private static final String BASE_PATH = "/api/v1/products/public/images/";

    public static String buildUrl(String filename) {
        if (filename == null || filename.isBlank()) {
            return null;
        }

        if (filename.startsWith("http://")
                || filename.startsWith("https://")
                || filename.startsWith("/api/")
                || filename.startsWith("data:image/")) {
            return filename;
        }

        if (!filename.contains(".")) {
            return BASE_PATH + filename + ".jpg";
        }

        return BASE_PATH + filename;
    }

    public static List<String> buildUrls(List<String> filenames) {
        if (filenames == null || filenames.isEmpty()) {
            return null;
        }
        return filenames.stream()
                .map(ImageUrlBuilder::buildUrl)
                .collect(Collectors.toList());
    }
}