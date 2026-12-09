package com.tripmind.domains.requests;

import com.tripmind.enums.ActivityStatus;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import com.tripmind.enums.SkipReason;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

/** Sửa một hoạt động. Trường nào null thì giữ nguyên. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateActivityRequest {

    @Size(max = 200, message = "Tên hoạt động tối đa 200 ký tự")
    private String title;
    private ActivityType activityType;
    private String placeId;
    @Size(max = 16)
    private String placeProvider;
    @Size(max = ValidationLimits.EXTERNAL_ID_MAX)
    private String placeExternalId;

    private LocalTime startTime;

    private LocalTime endTime;

    @Min(value = 0, message = "Chi phí dự kiến không được âm")
    private Long estimatedCost;
    private CostSource estimatedCostSource;

    @Size(max = 16)
    private String transportationMode;
    @Size(max = ValidationLimits.NOTES_MAX, message = "Ghi chú tối đa 2000 ký tự")
    private String notes;

    /** Đánh dấu thực hiện. {@code SKIPPED} bắt buộc kèm {@code skipReason} (FR-1004). */
    private ActivityStatus status;
    private SkipReason skipReason;

    private LocalTime actualStart;

    private LocalTime actualEnd;
}
