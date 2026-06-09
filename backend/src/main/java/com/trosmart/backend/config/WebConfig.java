package com.trosmart.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * WebConfig — cấu hình MVC.
 *
 * NOTE: Static file serving qua /uploads/** đã bị vô hiệu hóa.
 * Tất cả ảnh được lưu trên Cloudinary và truy cập qua URL Cloudinary trực tiếp.
 * Local filesystem trên Railway là ephemeral (mất khi redeploy).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    // Static /uploads/** serving đã được loại bỏ — dùng Cloudinary thay thế
}
