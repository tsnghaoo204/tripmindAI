package com.tripmind.domains.requests;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReorderActivitiesRequest {

    @NotEmpty(message = "Danh sách hoạt động không được để trống")
    @Size(max = 200, message = "Tối đa 200 hoạt động")
    private List<String> activityIds;
}
