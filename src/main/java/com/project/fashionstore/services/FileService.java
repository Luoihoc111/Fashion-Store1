package com.project.fashionstore.services;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface FileService {

    /**
     * Validate image file
     */
    boolean isValidImage(MultipartFile file);

    /**
     * Store image và return filename
     */
    String storeImage(MultipartFile file) throws IOException;

    /**
     * Delete image by filename
     */
    void deleteImage(String filename);

    /**
     * Load image resource để serve qua API
     */
    Resource loadImage(String filename) throws IOException;

    /**
     * Get public URL của image (Optional - cho Cloudinary)
     */
    String getImageUrl(String filename);

    String getContentType(String filename);

    String uploadImageFromBytes(byte[] imageBytes) throws IOException;

    void deleteAllFiles();
}