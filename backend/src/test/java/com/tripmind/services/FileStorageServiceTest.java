package com.tripmind.services;

import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @Mock
    private MinioClient minioClient;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService(minioClient);
        ReflectionTestUtils.setField(fileStorageService, "bucketName", "tripmind");
        ReflectionTestUtils.setField(fileStorageService, "publicUrl", "http://localhost:9000/tripmind");
    }

    @Test
    @DisplayName("Upload file ảnh hợp lệ trả về đường dẫn MinIO dạng folder/uuid.ext")
    void uploadValidImageFileReturnsMinioPath() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.jpg",
                "image/jpeg",
                "dummy image content".getBytes(StandardCharsets.UTF_8)
        );

        String path = fileStorageService.uploadFile("users", file);

        assertNotNull(path);
        assertTrue(path.startsWith("users/"), "Đường dẫn MinIO phải bắt đầu bằng thư mục chỉ định: " + path);
        assertTrue(path.endsWith(".jpg"), "Đường dẫn MinIO phải giữ đúng phần mở rộng: " + path);
    }

    @Test
    @DisplayName("Upload file định dạng cấm (như .exe, .sh) ném IllegalArgumentException")
    void uploadProhibitedExtensionThrowsException() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malicious.exe",
                "application/octet-stream",
                "danger".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(IllegalArgumentException.class, () -> fileStorageService.uploadFile("users", file));
    }

    @Test
    @DisplayName("Upload file rỗng ném IllegalArgumentException")
    void uploadEmptyFileThrowsException() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.png",
                "image/png",
                new byte[0]
        );

        assertThrows(IllegalArgumentException.class, () -> fileStorageService.uploadFile("users", emptyFile));
    }

    @Test
    @DisplayName("Resolve đúng MIME type tương ứng với đường dẫn ảnh")
    void resolveContentTypeReturnsCorrectMime() {
        assertEquals("image/jpeg", fileStorageService.resolveContentType("users/USER0000001/avatar.jpg"));
        assertEquals("image/png", fileStorageService.resolveContentType("places/PLACE0000001/photo.png"));
        assertEquals("image/webp", fileStorageService.resolveContentType("posts/POST0000001/cover.webp"));
        assertEquals("image/svg+xml", fileStorageService.resolveContentType("system/logo.svg"));
    }

    @Test
    @DisplayName("Lấy InputStream trả về dữ liệu hình ảnh (placeholder hoặc fallback)")
    void getFileInputStreamReturnsData() throws Exception {
        InputStream stream = fileStorageService.getFileInputStream("users/USER0000001/avatar.jpg");
        assertNotNull(stream);
        byte[] bytes = stream.readAllBytes();
        assertTrue(bytes.length > 0);
    }
}
