package com.multimart.service;

import com.multimart.config.AppProperties;
import com.multimart.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Lưu file upload vào thư mục local (app.upload-dir) và trả về URL công khai dạng /uploads/....
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private final AppProperties appProperties;
    private Path root;

    @PostConstruct
    void init() throws IOException {
        root = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(root);
        log.info("Upload directory: {}", root);
    }

    public static boolean isEmpty(MultipartFile file) {
        return file == null || file.isEmpty();
    }

    /**
     * @param folder thư mục con: products, shops, avatars, banners
     * @return URL tương đối, ví dụ /uploads/products/abc.jpg
     */
    public String store(MultipartFile file, String folder) {
        if (isEmpty(file)) throw new BusinessException("File trống");
        if (file.getSize() > MAX_SIZE) throw new BusinessException("Ảnh vượt quá 5MB");
        String ext = extension(file);
        if (!ALLOWED_EXT.contains(ext)) throw new BusinessException("Chỉ chấp nhận ảnh JPG, PNG, GIF, WEBP");
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException("File không phải là ảnh");
        }
        try {
            Path dir = root.resolve(folder).normalize();
            Files.createDirectories(dir);
            String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(name);
            try (var in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + folder + "/" + name;
        } catch (IOException e) {
            log.error("Không thể lưu file", e);
            throw new BusinessException("Không thể lưu file, vui lòng thử lại");
        }
    }

    /** Xóa file đã upload (bỏ qua nếu là ảnh demo hoặc URL ngoài). */
    public void delete(String url) {
        if (url == null || !url.startsWith("/uploads/")) return;
        try {
            Path path = root.resolve(url.substring("/uploads/".length())).normalize();
            if (path.startsWith(root)) Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Không thể xóa file {}", url, e);
        }
    }

    private String extension(MultipartFile file) {
        String original = file.getOriginalFilename();
        if (original != null && original.contains(".")) {
            return original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        String ct = file.getContentType();
        if (ct != null && ct.startsWith("image/")) {
            String sub = ct.substring("image/".length());
            return sub.equals("jpeg") ? "jpg" : sub;
        }
        return "";
    }
}
