package com.tripmind.domains.requests;

import com.tripmind.enums.UserRole;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminUpdateUserRequest {
    @Size(max = 120, message = "Họ và tên tối đa 120 ký tự")
    private String name;

    private UserRole role;

    private Boolean active;

    @Size(min = ValidationLimits.PASSWORD_MIN, max = ValidationLimits.PASSWORD_MAX, message = "Mật khẩu phải từ 8 đến 72 ký tự")
    @Pattern(regexp = ValidationLimits.PASSWORD_PATTERN, message = ValidationLimits.PASSWORD_PATTERN_MESSAGE)
    private String password;
}
