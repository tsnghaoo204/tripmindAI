package com.tripmind.domains.requests;

import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

/**
 * Thêm một hoạt động vào một ngày ({@code dayId} hoặc {@code dayNumber}).
 *
 * <p>Địa điểm không bắt buộc (DI-4). Gắn địa điểm theo một trong hai cách: {@code placeId}
 * của một dòng đã có trong CSDL, hoặc {@code placeProvider} + {@code placeExternalId} của
 * một kết quả tìm kiếm Google chưa được lưu — máy chủ nạp nó với {@code adopted_via = ITINERARY}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateActivityRequest {

    private String dayId;

    @Min(value = 1, message = "Số thứ tự ngày phải từ 1 trở lên")
    private Integer dayNumber;

    @NotBlank(message = "Vui lòng nhập tên hoạt động")
    @Size(max = 200, message = "Tên hoạt động tối đa 200 ký tự")
    private String title;

    private String placeId;

    @Size(max = 16)
    private String placeProvider;

    @Size(max = ValidationLimits.EXTERNAL_ID_MAX)
    private String placeExternalId;

    @NotNull(message = "Vui lòng chọn loại hoạt động")
    private ActivityType activityType;

    private LocalTime startTime;

    private LocalTime endTime;

    /** Bỏ trống = chưa biết chi phí (khác với 0 = miễn phí). */
    @Min(value = 0, message = "Chi phí dự kiến không được âm")
    private Long estimatedCost;

    /** {@code PRICE_LEVEL} khi người dùng giữ nguyên con số gợi ý; mặc định {@code USER}. */
    private CostSource estimatedCostSource;

    @Size(max = 16)
    private String transportationMode;

    @Size(max = ValidationLimits.NOTES_MAX, message = "Ghi chú tối đa 2000 ký tự")
    private String notes;
}
