package com.trosmart.backend.util;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * FileStorageUtil — Upload ảnh lên Cloudinary (cloud storage).
 *
 * Tại sao dùng Cloudinary thay vì local filesystem?
 *   Railway container có ephemeral filesystem: mỗi lần deploy/restart
 *   toàn bộ file bị xóa. Cloudinary lưu ảnh vĩnh viễn, trả về URL cố định.
 *
 * API không thay đổi so với version cũ:
 *   - store(file, subDir) → trả về URL đầy đủ của Cloudinary
 *   - delete(fileUrl)     → xóa ảnh khỏi Cloudinary theo public_id
 */
@Slf4j
@Component
public class FileStorageUtil {

    private final Cloudinary cloudinary;

    public FileStorageUtil(
            @Value("${app.cloudinary.cloud-name}") String cloudName,
            @Value("${app.cloudinary.api-key}")    String apiKey,
            @Value("${app.cloudinary.api-secret}") String apiSecret) {

        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key",    apiKey,
                "api_secret", apiSecret,
                "secure",     true          // luôn dùng HTTPS
        ));
    }

    /**
     * Upload file ảnh lên Cloudinary.
     *
     * @param file   MultipartFile từ HTTP request
     * @param subDir Thư mục con trên Cloudinary (vd: "avatars", "qr", "proofs", "posts")
     * @return       URL đầy đủ HTTPS của ảnh trên Cloudinary (lưu vào DB)
     */
    public String store(MultipartFile file, String subDir) throws IOException {
        validateFile(file);

        // Upload lên folder tương ứng trên Cloudinary
        Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "folder",       "rent_plus/" + subDir,   // folder trên Cloudinary
                        "resource_type","image",
                        // Tự động tối ưu chất lượng và format khi serve
                        "quality",      "auto",
                        "fetch_format", "auto"
                )
        );

        String secureUrl = (String) result.get("secure_url");
        log.info("Cloudinary upload OK — folder={}, url={}", subDir, secureUrl);
        return secureUrl;
    }

    /**
     * Xóa ảnh khỏi Cloudinary theo URL đã lưu trong DB.
     * Không throw nếu ảnh không tồn tại.
     */
    public void delete(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return;
        try {
            // Lấy public_id từ URL Cloudinary
            // VD: https://res.cloudinary.com/duqh8azos/image/upload/v123/rent_plus/avatars/abc.jpg
            //     → public_id = "rent_plus/avatars/abc"
            String publicId = extractPublicId(fileUrl);
            if (publicId != null) {
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
                log.info("Cloudinary delete OK — publicId={}", publicId);
            }
        } catch (Exception e) {
            log.warn("Cloudinary delete failed for url={}: {}", fileUrl, e.getMessage());
        }
    }

    // ── Private helpers ───────────────────────────────────────

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File không được để trống");
        }
        String ct = file.getContentType();
        if (ct == null || !ct.startsWith("image/")) {
            throw new IllegalArgumentException("Chỉ chấp nhận file ảnh (image/*)");
        }
        if (file.getSize() > 5 * 1024 * 1024) { // 5 MB
            throw new IllegalArgumentException("Kích thước file tối đa 5MB");
        }
    }

    /**
     * Trích xuất public_id từ URL Cloudinary để dùng khi xóa.
     * VD: ".../v1234/rent_plus/avatars/uuid.jpg" → "rent_plus/avatars/uuid"
     */
    private String extractPublicId(String url) {
        try {
            // Tìm vị trí sau "/upload/" hoặc "/upload/v{version}/"
            int uploadIdx = url.indexOf("/upload/");
            if (uploadIdx < 0) return null;

            String afterUpload = url.substring(uploadIdx + 8); // bỏ "/upload/"

            // Bỏ qua version nếu có (v1234567/)
            if (afterUpload.startsWith("v") && afterUpload.contains("/")) {
                int slashIdx = afterUpload.indexOf('/');
                String maybeVersion = afterUpload.substring(1, slashIdx);
                if (maybeVersion.matches("\\d+")) {
                    afterUpload = afterUpload.substring(slashIdx + 1);
                }
            }

            // Bỏ phần extension (.jpg, .png, ...)
            int dotIdx = afterUpload.lastIndexOf('.');
            return dotIdx > 0 ? afterUpload.substring(0, dotIdx) : afterUpload;

        } catch (Exception e) {
            log.warn("Không thể parse public_id từ URL: {}", url);
            return null;
        }
    }
}
