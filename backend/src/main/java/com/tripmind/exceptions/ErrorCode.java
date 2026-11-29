package com.tripmind.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Mã lỗi trả về trong trường {@code code} của phản hồi lỗi. Giao diện rẽ nhánh theo mã,
 * không theo câu chữ của {@code message}.
 */
@Getter
public enum ErrorCode {
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên yêu cầu"),
    PROPOSAL_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đề xuất AI"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Bạn cần đăng nhập hoặc thông tin xác thực không hợp lệ"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập tài nguyên này"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu đầu vào không hợp lệ"),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "Ngày kết thúc không được trước ngày bắt đầu"),
    INVALID_TIME_RANGE(HttpStatus.BAD_REQUEST, "Giờ kết thúc không được trước giờ bắt đầu"),
    TRIP_TOO_LONG(HttpStatus.UNPROCESSABLE_ENTITY, "Thời gian chuyến đi vượt quá số ngày cho phép"),
    DAYS_HAVE_ACTIVITIES(HttpStatus.UNPROCESSABLE_ENTITY, "Các ngày cần xóa vẫn còn hoạt động"),
    REORDER_SET_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "Danh sách sắp xếp không khớp với hoạt động trong ngày"),
    CURRENCY_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "Đơn vị tiền tệ khác với tiền tệ của chuyến đi"),
    TRIP_NOT_ENDED(HttpStatus.CONFLICT, "Chuyến đi chưa kết thúc"),
    TRIP_NOT_EMPTY(HttpStatus.CONFLICT, "Chuyến đi đã có hoạt động trong lịch trình"),
    PROPOSAL_NOT_PENDING(HttpStatus.CONFLICT, "Đề xuất AI không ở trạng thái chờ duyệt"),
    PROPOSAL_EXPIRED(HttpStatus.CONFLICT, "Đề xuất AI đã hết hạn"),
    PROPOSAL_STALE(HttpStatus.CONFLICT, "Lịch trình đã thay đổi sau khi đề xuất được tạo"),
    PROPOSAL_NOT_APPLIED(HttpStatus.CONFLICT, "Đề xuất AI chưa được áp dụng"),
    UNDO_WINDOW_CLOSED(HttpStatus.CONFLICT, "Đã hết thời gian hoàn tác"),
    UNDO_BLOCKED_BY_LATER(HttpStatus.CONFLICT, "Có đề xuất áp dụng sau đã tác động lên cùng hoạt động"),
    UNDO_NOT_AVAILABLE(HttpStatus.CONFLICT, "Đề xuất không có dữ liệu hoàn tác"),
    CONFLICT(HttpStatus.CONFLICT, "Dữ liệu bị xung đột"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Bạn thao tác quá nhanh, vui lòng thử lại sau"),
    AI_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "Trợ lý AI chưa được cấu hình"),
    AI_PROVIDER_ERROR(HttpStatus.BAD_GATEWAY, "Dịch vụ AI tạm thời gặp sự cố"),
    EXTERNAL_SERVICE_ERROR(HttpStatus.BAD_GATEWAY, "Dịch vụ bên thứ ba tạm thời không khả dụng"),
    DUPLICATE_TARGET(HttpStatus.UNPROCESSABLE_ENTITY, "Có nhiều hơn một thay đổi tác động cùng hoạt động"),
    CURRENCY_CHANGE_BLOCKED(HttpStatus.UNPROCESSABLE_ENTITY, "Không thể đổi đơn vị tiền tệ khi đã có chi phí"),
    AI_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "Trợ lý AI phản hồi quá lâu"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }
}
