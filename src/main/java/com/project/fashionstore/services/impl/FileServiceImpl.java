package com.project.fashionstore.services.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.services.FileService;
import com.project.fashionstore.utils.LocalizationUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {


    @Value("${cloudinary.cloud-name}")
    private String cloudName;

    @Value("${cloudinary.api-key}")
    private String apiKey;

    @Value("${cloudinary.api-secret}")
    private String apiSecret;

    @Value("${cloudinary.folder:fashionstore/products}")
    private String folder;

    private Cloudinary cloudinary;
    private final LocalizationUtils localizationUtils;

    // Tu dong chay 1 lan ngay khi app khoi dong xong de ket noi voi Cloudinary
    @PostConstruct
    public void init() {
        try {
            cloudinary = new Cloudinary(ObjectUtils.asMap(
                    "cloud_name", cloudName,
                    "api_key", apiKey,
                    "api_secret", apiSecret,
                    "secure", true
            ));

            log.info("✅ Cloudinary FileService initialized successfully");
            testConnection(); // Goi testConnection() o FileServiceImpl.java (dong 92)

        } catch (Exception e) {
            log.error("❌ Failed to initialize Cloudinary", e);
            throw new RuntimeException(localizationUtils.getMessage("file.upload.failed"), e);
        }
    }

    @Override
    // Xac dinh loai file anh (image/jpeg, image/png...) theo duoi ten file de tra ve trinh duyet
    public String getContentType(String filename) {
        if (filename == null) {
            return "application/octet-stream";
        }

        String lower = filename.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lower.endsWith(".png")) {
            return "image/png";
        } else if (lower.endsWith(".gif")) {
            return "image/gif";
        } else if (lower.endsWith(".webp")) {
            return "image/webp";
        } else if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        } else if (lower.endsWith(".bmp")) {
            return "image/bmp";
        }

        return "application/octet-stream";
    }

    private void testConnection() {
        try {
            Map result = cloudinary.api().ping(ObjectUtils.emptyMap());
            log.info("✅ Cloudinary connection successful: {}", result.get("status"));
        } catch (Exception e) {
            log.warn("⚠️ Cannot verify Cloudinary connection: {}", e.getMessage());
        }
    }

    // Kiem tra file upload co dung la anh (image/*) va dung luong <= 10MB khong
    @Override
    public boolean isValidImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/") && file.getSize() <= 10 * 1024 * 1024;
    }

    // Tai file anh tu form multipart len Cloudinary va tra ve ten file UUID + duoi mo rong
    @Override
    public String storeImage(MultipartFile file) throws IOException {
        if (!isValidImage(file)) { // Goi isValidImage() o FileServiceImpl.java (dong 101)
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED, localizationUtils.getMessage("file.upload.invalid"));
        }

        try {
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // Sinh ten ngau nhien UUID de khong bi trung ten anh tren Cloudinary
            String uuid = UUID.randomUUID().toString();
            String publicId = folder + "/" + uuid;

            // Upload mang byte anh len Cloudinary
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "resource_type", "image",
                            "overwrite", true
                    ));

            log.info("✅ File uploaded to Cloudinary: {}", publicId);

            return uuid + extension;

        } catch (Exception e) {
            log.error("❌ Failed to upload file to Cloudinary", e);
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED,localizationUtils.getMessage("file.upload.failed"));
        }
    }

    // Xoa anh khoi Cloudinary theo publicId
    @Override
    public void deleteImage(String filename) {
        if (filename == null || filename.isBlank()) return;
        try {
            String nameWithoutExtension = stripExtension(filename); // Goi stripExtension() dong 212
            String publicId = folder + "/" + nameWithoutExtension;

            cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "image"));
            log.info("✅ File deleted request sent for: {}", publicId);

        } catch (Exception e) {
            log.error("❌ Failed to delete file: {}", filename, e);
        }
    }

    // Tai anh tu Cloudinary ve dang Resource byte[] de API /products/public/images/{name} tra cho FE
    @Override
    public Resource loadImage(String filename) throws IOException {
        try {
            String url = getImageUrl(filename); // Goi getImageUrl() o FileServiceImpl.java (dong 190)

            if (url == null) {
                return null;
            }

            byte[] bytes;
            try (InputStream inputStream = new URL(url).openStream()) {
                bytes = inputStream.readAllBytes();
            }

            log.debug("✅ File loaded from Cloudinary: {} ({}KB)", filename, bytes.length / 1024);
            return new ByteArrayResource(bytes);

        } catch (Exception e) {
            log.error("❌ Failed to load file from Cloudinary: {}", filename, e);
            return null;
        }
    }

    // Tao URL https cua anh tren Cloudinary tu ten file UUID
    @Override
    public String getImageUrl(String filename) {
        if (filename == null || filename.isBlank()) {
            return null;
        }

        try {
            String nameWithoutExtension = stripExtension(filename); // Goi stripExtension() dong 212

            String publicId = folder + "/" + nameWithoutExtension;

            return cloudinary.url()
                    .resourceType("image")
                    .secure(true)
                    .generate(publicId);

        } catch (Exception e) {
            log.error("❌ Failed to generate URL for: {}", filename, e);
            return null;
        }
    }

    // Cat bo duoi .jpg/.png khoi ten file de lay publicId cho Cloudinary
    private String stripExtension(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(0, filename.lastIndexOf('.'));
        }
        return filename;
    }

    // Upload anh tu mang byte tho (dung khi import san pham co anh nhung tu file Excel)
    @Override
    public String uploadImageFromBytes(byte[] imageBytes) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED, localizationUtils.getMessage("file.upload.empty"));
        }

        try {
            String uuid = UUID.randomUUID().toString();
            String publicId = folder + "/" + uuid;

            Map<String, Object> options = ObjectUtils.asMap(
                    "public_id", publicId,
                    "resource_type", "image",
                    "overwrite", true
            );

            Map uploadResult = cloudinary.uploader().upload(imageBytes, options);

            log.info("✅ File uploaded to Cloudinary from bytes: {}", publicId);

            return uuid;

        } catch (Exception e) {
            log.error("❌ Failed to upload bytes to Cloudinary", e);
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED,
                    localizationUtils.getMessage("file.upload.failed"),e);
        }
    }

    @Override
    public void deleteAllFiles() {
        try {
            String nextCursor = null;
            Map<String, Object> params = new HashMap<>();
            params.put("type", "upload");
            params.put("resource_type", "image");
            params.put("all", true);

            do {
                if (nextCursor != null) {
                    params.put("next_cursor", nextCursor);
                }
                Map result = cloudinary.api().deleteResourcesByPrefix(folder, params);

                nextCursor = (String) result.get("next_cursor");

                log.info("🗑️ Đã xóa một đợt ảnh. Next cursor: {}", nextCursor);

            } while (nextCursor != null);

            log.info("✅ Đã xóa sạch SÀNH SANH toàn bộ ảnh!");

        } catch (Exception e) {
            log.error("❌ Lỗi khi xóa ảnh: {}", e.getMessage());
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED, "Lỗi xóa ảnh Cloudinary");
        }
    }
}