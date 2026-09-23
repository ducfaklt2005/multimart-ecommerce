package com.multimart.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình ứng dụng đọc từ application.properties với tiền tố "app".
 */
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    /** Thư mục lưu file upload (ảnh sản phẩm, logo shop, avatar). */
    private String uploadDir = "uploads";

    /** Có tự sinh dữ liệu mẫu khi DB trống hay không. */
    private boolean seed = true;

    /** Khóa remember-me. */
    private String rememberMeKey = "multimart-remember-me-key";
}
