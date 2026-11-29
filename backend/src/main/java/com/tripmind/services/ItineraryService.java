package com.tripmind.services;

import com.tripmind.domains.requests.CreateActivityRequest;
import com.tripmind.domains.requests.UpdateActivityRequest;
import com.tripmind.domains.responses.ActivityResponse;
import com.tripmind.domains.responses.CostEstimateResponse;
import com.tripmind.domains.responses.ItineraryDayResponse;
import com.tripmind.domains.responses.ItineraryResponse;
import com.tripmind.enums.ActivityType;

import java.util.List;

public interface ItineraryService {

    ItineraryResponse getItinerary(String userId, String tripId);

    ActivityResponse addActivity(String userId, String tripId, CreateActivityRequest request);

    ActivityResponse updateActivity(String userId, String activityId, UpdateActivityRequest request);

    void deleteActivity(String userId, String activityId);

    ItineraryDayResponse reorderActivities(String userId, String dayId, List<String> activityIds);

    /**
     * Gợi ý chi phí cho một hoạt động: theo {@code placeId} đã có trong CSDL, hoặc theo
     * {@code priceLevel} lấy từ kết quả tìm kiếm khi địa điểm chưa được lưu.
     */
    CostEstimateResponse estimateCost(String userId, String tripId, String placeId, Integer priceLevel, ActivityType activityType);
}
