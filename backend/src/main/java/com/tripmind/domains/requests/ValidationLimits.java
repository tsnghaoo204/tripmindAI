package com.tripmind.domains.requests;

/** Giới hạn dùng chung cho các trường văn bản tự do trong request. */
public final class ValidationLimits {

    private ValidationLimits() {}

    /** Chỉ chấp nhận URL https, không khoảng trắng hay ký tự chèn HTML. */
    public static final String HTTPS_URL = "^https://[^\\s<>\"']+$";
    public static final String HTTPS_URL_MESSAGE = "Đường dẫn phải bắt đầu bằng https:// và không chứa khoảng trắng";

    /**
     * Chấp nhận đường dẫn đối tượng MinIO (vd: users/USER0000001/avatar.jpg, posts/POST0000001/photo1.jpg)
     * hoặc URL HTTPS truyền thống.
     */
    public static final String IMAGE_PATH_OR_URL = "^(https://[^\\s<>\"']+|[a-zA-Z0-9_-]+(/[a-zA-Z0-9_.-]+)+)$";
    public static final String IMAGE_PATH_OR_URL_MESSAGE = "Đường dẫn ảnh phải là đường dẫn MinIO hợp lệ (vd: users/USER0000001/avatar.jpg) hoặc URL https://";

    public static final int URL_MAX = 2048;
    public static final int NOTES_MAX = 2000;
    public static final int EXTERNAL_ID_MAX = 255;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 72;
    /** Mật khẩu phải có ít nhất một chữ cái và một chữ số. */
    public static final String PASSWORD_PATTERN = "^(?=.*\\p{L})(?=.*\\d).*$";
    public static final String PASSWORD_PATTERN_MESSAGE = "Mật khẩu phải có cả chữ cái và chữ số";
}
