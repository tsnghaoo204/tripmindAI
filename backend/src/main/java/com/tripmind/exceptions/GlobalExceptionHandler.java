package com.tripmind.exceptions;

import com.tripmind.configurations.security.RequestSizeLimitFilter;
import com.tripmind.domains.responses.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Object>> handleAppException(AppException ex) {
        ErrorCode code = ex.getErrorCode();
        // Đặt sẵn Content-Type: lỗi trước khi mở luồng SSE (Accept: text/event-stream) vẫn trả được JSON.
        return ResponseEntity.status(code.getStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.fail(code.name(), userMessage(code, ex.getMessage()), ex.getDetails()));
    }

    /**
     * Thông điệp hiện cho người dùng: nhiều chỗ ném lỗi kèm câu tiếng Anh cho log/dev; câu không có
     * ký tự tiếng Việt thì thay bằng thông điệp tiếng Việt mặc định của mã lỗi.
     */
    public static String userMessage(ErrorCode code, String message) {
        if (message == null || message.isBlank() || message.chars().allMatch(c -> c < 128)) {
            return code.getDefaultMessage();
        }
        return message;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage()));
        ex.getBindingResult().getGlobalErrors().forEach(error ->
                errors.put(error.getObjectName(), error.getDefaultMessage()));
        String summary = errors.values().stream().findFirst().orElse("Dữ liệu đầu vào không hợp lệ");
        return badRequest(summary, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> errors.put(v.getPropertyPath().toString(), v.getMessage()));
        String summary = errors.values().stream().findFirst().orElse("Dữ liệu đầu vào không hợp lệ");
        return badRequest(summary, errors);
    }

    /** JSON hỏng, sai kiểu, hoặc giá trị enum không hợp lệ (ví dụ {@code "status": "FOO"}). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        if (ex.getMostSpecificCause() instanceof RequestSizeLimitFilter.PayloadTooLargeException) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(ApiResponse.fail("PAYLOAD_TOO_LARGE", "Dữ liệu gửi lên quá lớn", null));
        }
        // Không trả nguyên văn lỗi Jackson: lộ tên lớp và cấu trúc nội bộ
        log.debug("Body khong doc duoc: {}", ex.getMostSpecificCause().getMessage());
        return badRequest("Dữ liệu gửi lên không đúng định dạng", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return badRequest("Giá trị tham số '" + ex.getName() + "' không hợp lệ", null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return badRequest("Thiếu tham số bắt buộc '" + ex.getParameterName() + "'", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.fail(ErrorCode.FORBIDDEN.name(), "Bạn không có quyền thực hiện thao tác này", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.fail(ErrorCode.RESOURCE_NOT_FOUND.name(), "Không tìm thấy tài nguyên yêu cầu", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.fail(ErrorCode.VALIDATION_ERROR.name(), "Phương thức " + ex.getMethod() + " không được hỗ trợ", null));
    }

    /** Ràng buộc CSDL chặn lại (trùng khoá, vi phạm CHECK) mà tầng dịch vụ chưa bắt trước. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Rang buoc CSDL tu choi ghi: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.fail(ErrorCode.CONFLICT.name(), "Dữ liệu vi phạm ràng buộc hệ thống", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGeneralException(Exception ex) {
        log.error("Loi khong luong truoc", ex);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.fail(ErrorCode.INTERNAL_SERVER_ERROR.name(),
                        "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau", null));
    }

    private ResponseEntity<ApiResponse<Object>> badRequest(String message, Object details) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.fail(ErrorCode.VALIDATION_ERROR.name(), message, details));
    }
}
