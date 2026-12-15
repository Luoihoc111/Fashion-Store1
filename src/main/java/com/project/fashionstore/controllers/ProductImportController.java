package com.project.fashionstore.controllers;

import com.project.fashionstore.services.ProductImportService;
import com.project.fashionstore.utils.LocalizationUtils; // Import Utils
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.prefix}/products")

@RequiredArgsConstructor
public class ProductImportController {

    private final ProductImportService productImportService;
    private final LocalizationUtils localizationUtils;

    // Admin upload file Excel .xlsx de import hang loat san pham (can quyen PRODUCT_IMPORT)
    @PreAuthorize("hasAuthority('PRODUCT_IMPORT')")
    @PostMapping(value = "/admin/uploads/excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> importProducts(@RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest().body(localizationUtils.getMessage("product.upload.file.empty"));
            }
            if (file.getOriginalFilename() == null || !file.getOriginalFilename().endsWith(".xlsx")) {
                return ResponseEntity.badRequest().body(localizationUtils.getMessage("product.upload.file.format_error"));
            }

            // Goi ham importProducts() o ProductImportServiceImpl.java (dong 43)
            List<String> errorReport = productImportService.importProducts(file);

            if (errorReport.isEmpty()) {
                // Key: "product.import.success"
                return ResponseEntity.ok(localizationUtils.getMessage("product.import.success"));
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("status", "partial_success");
                // Key: "product.import.partial_success"
                response.put("message", localizationUtils.getMessage("product.import.partial_success"));
                response.put("errors", errorReport);
                return ResponseEntity.ok(response);
            }

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi hệ thống: " + e.getMessage());
        }
    }
}