package com.tripmind.domains.requests;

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
public class UpdateProfileRequest {

    @Size(max = 120, message = "Họ và tên tối đa 120 ký tự")
    @Pattern(regexp = "(?s).*\\S.*", message = "Họ và tên không được để trống")
    private String name;

    /** Chuỗi rỗng để xoá ảnh đại diện. */
    @Size(max = ValidationLimits.URL_MAX)
    @Pattern(regexp = "^$|" + ValidationLimits.IMAGE_PATH_OR_URL, message = ValidationLimits.IMAGE_PATH_OR_URL_MESSAGE)
    private String avatarUrl;
}
