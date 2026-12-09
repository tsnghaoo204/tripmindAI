package com.tripmind.services;

import io.minio.*;
import io.minio.errors.MinioException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final MinioClient minioClient;

    @Value("${minio.bucket-name:tripmind}")
    private String bucketName;

    @Value("${minio.public-url:http://localhost:9000/tripmind}")
    private String publicUrl;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            // Không nhận .svg: SVG chứa được script, phục vụ cùng domain sẽ thành XSS lưu trữ
            ".jpg", ".jpeg", ".png", ".webp", ".gif"
    );

    private static final Path FALLBACK_STORAGE_DIR = Paths.get("data", "minio-storage");

    private static final long RECONNECT_COOLDOWN_MS = 10_000L;

    private volatile boolean minioConnected = false;

    private volatile long lastReconnectAttemptMs = 0L;

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(FALLBACK_STORAGE_DIR.resolve(bucketName));
            connectAndEnsureBucket(false);
        } catch (Exception e) {
            log.warn("Chưa thể kết nối tới MinIO server ({}: {}). Hệ thống tạm dùng lưu trữ dự phòng tại '{}' và sẽ tự động thử kết nối lại.",
                    e.getClass().getSimpleName(), e.getMessage(), FALLBACK_STORAGE_DIR);
            minioConnected = false;
            lastReconnectAttemptMs = System.currentTimeMillis();
        }
    }

    private synchronized void connectAndEnsureBucket(boolean reconnecting) throws Exception {
        boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!found) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("Đã tạo mới MinIO bucket '{}'", bucketName);
            applyPublicReadPolicy();
        } else if (reconnecting) {
            log.info("Đã kết nối lại thành công tới MinIO server, bucket '{}' sẵn sàng", bucketName);
        } else {
            log.info("MinIO bucket '{}' đã tồn tại và sẵn sàng", bucketName);
        }
        minioConnected = true;
    }

    private void tryReconnectIfDue() {
        if (minioConnected) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastReconnectAttemptMs < RECONNECT_COOLDOWN_MS) {
            return;
        }
        lastReconnectAttemptMs = now;
        try {
            connectAndEnsureBucket(true);
        } catch (Exception e) {
            log.debug("Chưa thể kết nối lại tới MinIO: {}", e.getMessage());
            minioConnected = false;
        }
    }

    private void applyPublicReadPolicy() {
        try {
            String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/*"]
                    }
                  ]
                }
                """.formatted(bucketName);
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucketName).config(policy).build());
        } catch (Exception e) {
            log.debug("Không thể áp dụng public policy tự động cho MinIO bucket: {}", e.getMessage());
        }
    }

    /**
     * Tải tệp lên MinIO và trả về MinIO path (vd: users/USER0000001/a1b2c3d4.jpg).
     */
    static final long MAX_UPLOAD_BYTES = 10L * 1024 * 1024;

    /** Kiểm tra "magic bytes" đầu tệp khớp với đuôi ảnh khai báo. */
    static boolean matchesSignature(String extension, byte[] h, int n) {
        return switch (extension) {
            case ".png" -> n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case ".jpg", ".jpeg" -> n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case ".gif" -> n >= 6 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
            case ".webp" -> n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }

    public String uploadFile(String folder, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Tệp tải lên không được để trống");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase(Locale.ROOT);
        }

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Định dạng tệp không được hỗ trợ. Chỉ chấp nhận ảnh: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Ảnh quá lớn, tối đa " + (MAX_UPLOAD_BYTES / 1024 / 1024) + " MB");
        }
        byte[] head = new byte[16];
        int read;
        try (var in = file.getInputStream()) {
            read = in.readNBytes(head, 0, head.length);
        }
        if (!matchesSignature(extension, head, read)) {
            throw new IllegalArgumentException("Nội dung tệp không phải ảnh " + extension.substring(1).toUpperCase(Locale.ROOT) + " hợp lệ");
        }

        String safeFolder = (folder == null || folder.isBlank()) ? "general" : folder.replaceAll("[^a-zA-Z0-9_-]", "");
        String uniqueId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String objectPath = safeFolder + "/" + uniqueId + extension;
        // Kiểu nội dung theo đuôi đã kiểm tra chữ ký, không tin Content-Type client gửi
        String contentType = getContentTypeForExtension(extension);

        // 1. Luôn ghi bản sao vào fallback storage
        try {
            Path targetPath = FALLBACK_STORAGE_DIR.resolve(bucketName).resolve(objectPath);
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            log.warn("Không thể lưu bản sao cục bộ: {}", e.getMessage());
        }

        // 2. Tải lên MinIO
        try {
            ensureBucketExists();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectPath)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );
            minioConnected = true;
            log.info("Tải tệp lên MinIO thành công: bucket={}, path={}", bucketName, objectPath);
        } catch (Exception e) {
            log.warn("Lỗi khi tải tệp lên MinIO ({}), sử dụng bản sao cục bộ: {}", e.getMessage(), objectPath);
        }

        return objectPath;
    }

    /**
     * Ghi đè hoặc tạo tệp ảnh trực tiếp từ mảng byte theo đúng đường dẫn minio path (phục vụ seed mock).
     */
    public void saveBytes(String objectPath, byte[] data, String contentType) {
        String cleanPath = sanitizePath(objectPath);
        try {
            Path targetPath = FALLBACK_STORAGE_DIR.resolve(bucketName).resolve(cleanPath);
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, data);
        } catch (Exception e) {
            log.warn("Không thể lưu byte cục bộ cho {}: {}", cleanPath, e.getMessage());
        }

        try {
            ensureBucketExists();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(cleanPath)
                            .stream(new ByteArrayInputStream(data), data.length, -1)
                            .contentType(contentType)
                            .build()
            );
            minioConnected = true;
        } catch (Exception e) {
            log.debug("Lưu byte lên MinIO chưa khả dụng: {}", e.getMessage());
        }
    }

    /**
     * Lấy InputStream của đối tượng từ MinIO hoặc fallback storage.
     */
    public InputStream getFileInputStream(String objectPath) throws IOException {
        String cleanPath = sanitizePath(objectPath);

        tryReconnectIfDue();

        // 1. Thử lấy từ MinIO
        if (minioConnected) {
            try {
                InputStream stream = minioClient.getObject(
                        GetObjectArgs.builder()
                                .bucket(bucketName)
                                .object(cleanPath)
                                .build()
                );
                if (stream != null) {
                    return stream;
                }
            } catch (Exception e) {
                log.debug("Không tìm thấy trong MinIO ({}): {}", cleanPath, e.getMessage());
            }
        }

        // 2. Thử lấy từ local fallback
        Path localPath = FALLBACK_STORAGE_DIR.resolve(bucketName).resolve(cleanPath);
        if (Files.exists(localPath)) {
            return Files.newInputStream(localPath);
        }

        // 3. Nếu không tồn tại tệp vật lý, tự sinh ảnh SVG placeholder trang nhã theo danh mục
        return generatePlaceholderSvg(cleanPath);
    }

    public String resolveContentType(String objectPath) {
        String clean = sanitizePath(objectPath).toLowerCase(Locale.ROOT);
        if (clean.endsWith(".png")) return "image/png";
        if (clean.endsWith(".webp")) return "image/webp";
        if (clean.endsWith(".gif")) return "image/gif";
        if (clean.endsWith(".svg")) return "image/svg+xml";
        return "image/jpeg";
    }

    public void deleteFile(String objectPath) {
        String cleanPath = sanitizePath(objectPath);
        try {
            Path localPath = FALLBACK_STORAGE_DIR.resolve(bucketName).resolve(cleanPath);
            Files.deleteIfExists(localPath);
        } catch (Exception ignored) {}

        if (minioConnected) {
            try {
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(bucketName)
                                .object(cleanPath)
                                .build()
                );
            } catch (Exception e) {
                log.warn("Lỗi xoá tệp MinIO: {}", e.getMessage());
            }
        }
    }

    private void ensureBucketExists() throws Exception {
        if (!minioConnected) {
            connectAndEnsureBucket(true);
        }
    }

    private String sanitizePath(String path) {
        if (path == null) return "unknown";
        String clean = path.replace("\\", "/").trim();
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (clean.startsWith(bucketName + "/")) {
            clean = clean.substring(bucketName.length() + 1);
        }
        return clean.replaceAll("\\.\\.", "");
    }

    private String getContentTypeForExtension(String ext) {
        return switch (ext.toLowerCase(Locale.ROOT)) {
            case ".png" -> "image/png";
            case ".webp" -> "image/webp";
            case ".gif" -> "image/gif";
            case ".svg" -> "image/svg+xml";
            default -> "image/jpeg";
        };
    }

    /**
     * Tạo ảnh SVG placeholder vector trang nhã nếu tệp chưa được tải lên thật,
     * đảm bảo UI không bao giờ bị lỗi 404 ảnh vỡ.
     */
    private InputStream generatePlaceholderSvg(String path) {
        String label = "TripMind";
        String sub = "Hình ảnh MinIO";
        String bg = "#1d5c55";
        String fg = "#f6f4ee";

        if (path.contains("user") || path.contains("avatar")) {
            label = "TripMind User";
            sub = "Avatar: " + path.substring(Math.max(0, path.lastIndexOf("/") + 1));
            bg = "#1d5c55";
        } else if (path.contains("place")) {
            label = "TripMind Place";
            sub = "Địa điểm: " + path.substring(Math.max(0, path.lastIndexOf("/") + 1));
            bg = "#2c5e70";
        } else if (path.contains("post")) {
            label = "TripMind Community";
            sub = "Bài viết: " + path.substring(Math.max(0, path.lastIndexOf("/") + 1));
            bg = "#7a5027";
        }

        String svg = """
            <svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600">
              <rect width="800" height="600" fill="%s"/>
              <circle cx="400" cy="240" r="80" fill="%s" fill-opacity="0.15"/>
              <path d="M360 280 L440 280 L400 200 Z" fill="%s" fill-opacity="0.6"/>
              <text x="400" y="380" font-family="system-ui, sans-serif" font-size="28" font-weight="bold" fill="%s" text-anchor="middle">%s</text>
              <text x="400" y="420" font-family="system-ui, sans-serif" font-size="16" fill="%s" fill-opacity="0.8" text-anchor="middle">%s</text>
              <text x="400" y="550" font-family="monospace" font-size="12" fill="%s" fill-opacity="0.5" text-anchor="middle">MinIO Object: %s</text>
            </svg>
            """.formatted(bg, fg, fg, fg, label, fg, sub, fg, path);

        return new ByteArrayInputStream(svg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
