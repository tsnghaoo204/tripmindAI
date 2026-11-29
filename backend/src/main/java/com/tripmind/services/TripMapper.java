package com.tripmind.services;

import com.tripmind.configurations.properties.TripProperties;
import com.tripmind.domains.models.GroupProfile;
import com.tripmind.domains.models.TravelPlan;
import com.tripmind.domains.responses.DestinationResponse;
import com.tripmind.domains.responses.TripResponse;
import com.tripmind.entities.TripEntity;
import com.tripmind.repositories.ActivityRepository;
import com.tripmind.repositories.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dựng {@link TripResponse}, kèm giai đoạn và tiến độ lập kế hoạch tính tại chỗ (không lưu cột). */
@Component
@RequiredArgsConstructor
public class TripMapper {

    private final TripRepository tripRepository;
    private final ActivityRepository activityRepository;
    private final TripClock tripClock;
    private final TripProperties tripProperties;

    public TripResponse toDetail(TripEntity trip) {
        TripResponse response = toSummary(trip, plannedDays(List.of(trip)).getOrDefault(trip.getId(), 0L));
        Map<String, Long> counts = new HashMap<>();
        if (trip.getId() != null) {
            for (Object[] row : activityRepository.countByDay(trip.getId())) {
                counts.put((String) row[0], (Long) row[1]);
            }
        }
        response.setDays(trip.getDays().stream()
                .map(day -> TripResponse.DaySummary.builder()
                        .id(day.getId())
                        .dayNumber(day.getDayNumber())
                        .date(day.getDate())
                        .note(day.getNote())
                        .activityCount(day.getId() == null ? 0 : counts.getOrDefault(day.getId(), 0L).intValue())
                        .build())
                .toList());
        return response;
    }

    public List<TripResponse> toSummaries(List<TripEntity> trips) {
        Map<String, Long> planned = plannedDays(trips);
        return trips.stream()
                .map(trip -> toSummary(trip, planned.getOrDefault(trip.getId(), 0L)))
                .toList();
    }

    private TripResponse toSummary(TripEntity trip, long plannedDays) {
        int totalDays = trip.lengthInDays();
        return TripResponse.builder()
                .id(trip.getId())
                .name(trip.getName())
                .destination(DestinationResponse.fromEntity(trip.getDestination()))
                .startDate(trip.getStartDate())
                .endDate(trip.getEndDate())
                .totalDays(totalDays)
                .travelers(trip.getTravelers())
                .budget(trip.getBudget())
                .currency(trip.getCurrency())
                .travelStyle(trip.getTravelStyle())
                .budgetPreference(trip.getBudgetPreference())
                .preferences(trip.getPreferences())
                .groupProfile(trip.getGroupProfile() == null ? GroupProfile.empty() : trip.getGroupProfile())
                .travelPlan(trip.getTravelPlan() == null ? TravelPlan.empty() : trip.getTravelPlan())
                .phase(tripClock.phase(trip))
                .phaseSource(trip.getPhaseOverride() == null ? "AUTO" : "MANUAL")
                .today(tripClock.today(trip))
                .planningProgress(totalDays == 0 ? 0 : (int) Math.round(plannedDays * 100.0 / totalDays))
                .createdAt(trip.getCreatedAt())
                .updatedAt(trip.getUpdatedAt())
                .build();
    }

    private Map<String, Long> plannedDays(List<TripEntity> trips) {
        Map<String, Long> result = new HashMap<>();
        if (trips.isEmpty() || trips.stream().anyMatch(t -> t.getId() == null)) {
            return result;
        }
        List<String> ids = trips.stream().map(TripEntity::getId).toList();
        for (Object[] row : tripRepository.countPlannedDays(ids, tripProperties.plannedDayMinActivities())) {
            result.put((String) row[0], (Long) row[1]);
        }
        return result;
    }
}
