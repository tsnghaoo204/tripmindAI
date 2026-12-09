package com.tripmind.domains.requests;

import com.tripmind.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminCreateUserRequest {
    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 254)
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = ValidationLimits.PASSWORD_MIN, max = ValidationLimits.PASSWORD_MAX, message = "Mật khẩu phải từ 8 đến 72 ký tự")
    @Pattern(regexp = ValidationLimits.PASSWORD_PATTERN, message = ValidationLimits.PASSWORD_PATTERN_MESSAGE)
    private String password;

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 120, message = "Họ và tên tối đa 120 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn vai trò")
    private UserRole role = UserRole.USER;
}
