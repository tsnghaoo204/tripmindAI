package com.tripmind.domains.requests;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 254, message = "Email không được vượt quá 254 ký tự")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = ValidationLimits.PASSWORD_MIN, max = ValidationLimits.PASSWORD_MAX, message = "Mật khẩu phải từ 8 đến 72 ký tự")
    @Pattern(regexp = ValidationLimits.PASSWORD_PATTERN, message = ValidationLimits.PASSWORD_PATTERN_MESSAGE)
    private String password;

    private String confirmPassword;

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 120, message = "Họ và tên không được vượt quá 120 ký tự")
    private String name;
}
