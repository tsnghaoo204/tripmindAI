package com.tripmind.domains.requests;

import com.tripmind.domains.models.GroupProfile;
import com.tripmind.domains.models.TravelPlan;
import com.tripmind.enums.BudgetPreference;
import com.tripmind.enums.TravelStyle;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTripRequest {

    /**
     * Điểm đến đã có trong bảng {@code destinations} — trường hợp người dùng chọn từ danh
     * sách gợi ý. Không còn bắt buộc: hai trường dưới đây phục vụ những nơi chưa từng ai đi.
     */
    private String destinationId;

    /**
     * Google {@code place_id} khi người dùng chọn một thành phố mới từ kết quả Places.
     * Máy chủ gọi Place Details rồi tự ghi thêm dòng vào {@code destinations}.
     */
    @Size(max = ValidationLimits.EXTERNAL_ID_MAX)
    private String destinationPlaceId;

    /**
     * Dữ liệu điểm đến client đã có sẵn từ lượt tìm kiếm — dùng khi không muốn máy chủ
     * gọi lại Place Details, hoặc khi người dùng tự nhập một nơi Google không trả về.
     */
    @Valid
    private DestinationInput destinationData;

    @NotBlank(message = "Vui lòng nhập tên chuyến đi")
    @Size(max = 160, message = "Tên chuyến đi tối đa 160 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn ngày đi")
    @FutureOrPresent(message = "Ngày đi không được ở quá khứ")
    private LocalDate startDate;

    @NotNull(message = "Vui lòng chọn ngày về")
    private LocalDate endDate;

    @Min(value = 1, message = "Số người đi phải từ 1 trở lên")
    @Builder.Default
    private int travelers = 1;

    @Min(value = 0, message = "Ngân sách không được âm")
    private Long budget;

    @Builder.Default
    @Pattern(regexp = "^[A-Z]{3}$", message = "Mã tiền tệ phải theo chuẩn ISO-4217, VD: VND")
    private String currency = "VND";

    /** Bỏ trống thì lấy sở thích mặc định của tài khoản ({@code user_preferences}). */
    private TravelStyle travelStyle;

    private BudgetPreference budgetPreference;

    @Size(max = 20, message = "Tối đa 20 sở thích")
    private List<@Size(max = 40) String> preferences;

    @Valid
    private GroupProfile groupProfile;

    @Valid
    private TravelPlan travelPlan;

    /**
     * Đúng một trong ba đường xác định điểm đến là đủ; không có đường nào thì chuyến đi
     * không có đích. Kiểm ở đây thay vì ở service để lỗi trả về đúng dạng 400 kèm tên trường.
     */
    @JsonIgnore
    @AssertTrue(message = "Vui lòng chọn điểm đến")
    public boolean isDestinationProvided() {
        return (destinationId != null && !destinationId.isBlank())
                || (destinationPlaceId != null && !destinationPlaceId.isBlank())
                || destinationData != null;
    }
}
