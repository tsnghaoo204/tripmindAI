package com.tripmind.controllers;

import com.tripmind.domains.responses.ApiResponse;
import com.tripmind.domains.responses.FileUploadResponse;
import com.tripmind.services.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Tag(name = "Files & Storage", description = "MinIO Object Storage APIs for avatars, place photos and blog media")
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải tệp hình ảnh lên MinIO", description = "Lưu tệp vào MinIO bucket và trả về đường dẫn MinIO path")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false, defaultValue = "uploads") String folder) {
        try {
            String path = fileStorageService.uploadFile(folder, file);
            String viewUrl = "/api/files/view?path=" + path;

            FileUploadResponse response = FileUploadResponse.builder()
                    .path(path)
                    .url(viewUrl)
                    .filename(file.getOriginalFilename())
                    .size(file.getSize())
                    .contentType(file.getContentType())
                    .build();

            return ResponseEntity.ok(ApiResponse.ok("Đã tải ảnh lên", response));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.fail("INVALID_FILE", e.getMessage(), null));
        } catch (Exception e) {
            log.error("Lỗi khi tải tệp lên MinIO", e);
            return ResponseEntity.internalServerError().body(ApiResponse.fail("UPLOAD_ERROR", "Lỗi lưu trữ tệp: " + e.getMessage(), null));
        }
    }

    @GetMapping("/view")
    @Operation(summary = "Xem tệp ảnh trực tiếp từ MinIO", description = "Truy xuất luồng nhị phân của tệp đối tượng MinIO theo path")
    public ResponseEntity<Resource> viewFile(@RequestParam("path") String path) {
        try {
            InputStream inputStream = fileStorageService.getFileInputStream(path);
            String contentType = fileStorageService.resolveContentType(path);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                    // Mở thẳng link ảnh cũng không chạy được script (phòng ảnh SVG cũ trong kho)
                    .header("Content-Security-Policy", "default-src 'none'; img-src 'self' data:; style-src 'unsafe-inline'; sandbox")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(new InputStreamResource(inputStream));
        } catch (Exception e) {
            log.warn("Không thể xem tệp {}: {}", path, e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/download")
    @Operation(summary = "Tải tệp từ MinIO về máy", description = "Tải đối tượng MinIO dưới dạng file đính kèm")
    public ResponseEntity<Resource> downloadFile(@RequestParam("path") String path) {
        try {
            InputStream inputStream = fileStorageService.getFileInputStream(path);
            String contentType = fileStorageService.resolveContentType(path);
            String filename = path.contains("/") ? path.substring(path.lastIndexOf("/") + 1) : path;

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(new InputStreamResource(inputStream));
        } catch (Exception e) {
            log.warn("Không thể tải tệp {}: {}", path, e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }
}
