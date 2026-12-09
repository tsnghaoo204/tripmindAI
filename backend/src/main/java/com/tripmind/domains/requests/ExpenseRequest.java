package com.tripmind.domains.requests;

import com.tripmind.enums.ExpenseCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Ghi hoặc sửa một khoản chi thực tế. Ngày chi được phép trước ngày đi (đặt phòng, mua vé
 * từ sớm). {@code currency} bỏ trống thì lấy tiền của chuyến; khác tiền của chuyến thì bị từ
 * chối vì hệ thống không quy đổi tỷ giá (BR-401).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseRequest {

    @NotNull(message = "Vui lòng chọn hạng mục")
    private ExpenseCategory category;

    @NotNull(message = "Vui lòng nhập số tiền")
    @Min(value = 0, message = "Số tiền không được âm")
    private Long amount;

    @Pattern(regexp = "^[A-Z]{3}$", message = "Mã tiền tệ phải theo chuẩn ISO-4217, VD: VND")
    private String currency;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    @NotNull(message = "Vui lòng chọn ngày chi")
    private LocalDate expenseDate;

    private String activityId;
}
