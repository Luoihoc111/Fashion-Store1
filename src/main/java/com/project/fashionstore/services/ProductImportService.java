package com.project.fashionstore.services;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

public interface ProductImportService {
    // Trả về danh sách thông báo lỗi (List rỗng = thành công 100%)
    List<String> importProducts(MultipartFile file) throws IOException;
}