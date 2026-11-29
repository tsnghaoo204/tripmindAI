package com.tripmind.services;

import com.tripmind.domains.requests.PlaceRatingRequest;
import com.tripmind.domains.responses.PlaceRatingResponse;
import com.tripmind.domains.responses.PlaceResponse;
import com.tripmind.entities.ActivityEntity;
import com.tripmind.entities.PlaceEntity;
import com.tripmind.entities.TripEntity;
import com.tripmind.entities.UserPlaceEntity;
import com.tripmind.enums.ActivityStatus;
import com.tripmind.enums.TripPhase;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.ActivityRepository;
import com.tripmind.repositories.UserPlaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Đánh giá địa điểm ở tab "Nhìn lại" của chuyến đã kết thúc. Mỗi người một ý kiến cho một chỗ
 * (đánh giá lại thì ghi đè). Trợ lý đọc bảng này để không gợi ý lại chỗ đã chê.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlaceRatingService {

    private final UserPlaceRepository userPlaceRepository;
    private final ActivityRepository activityRepository;
    private final TripService tripService;
    private final TripClock tripClock;

    /** Các địa điểm có trong lịch trình chuyến (trừ hoạt động đã bỏ), kèm đánh giá hiện tại. */
    @Transactional(readOnly = true)
    public List<PlaceRatingResponse> reviewPlaces(String userId, String tripId) {
        tripService.getOwnedTrip(userId, tripId);
        Map<String, PlaceEntity> places = new LinkedHashMap<>();
        Map<String, Set<Integer>> days = new HashMap<>();
        for (ActivityEntity a : activityRepository.findWithPlacesByTripId(tripId)) {
            if (a.getPlace() == null || a.getStatus() == ActivityStatus.SKIPPED) {
                continue;
            }
            places.putIfAbsent(a.getPlace().getId(), a.getPlace());
            days.computeIfAbsent(a.getPlace().getId(), k -> new TreeSet<>()).add((int) a.getItineraryDay().getDayNumber());
        }
        List<PlaceRatingResponse> result = new ArrayList<>();
        for (PlaceEntity place : places.values()) {
            Optional<UserPlaceEntity> rating = userPlaceRepository.findByUserIdAndPlaceId(userId, place.getId())
                    .filter(r -> r.getVerdict() != null);
            result.add(PlaceRatingResponse.builder()
                    .place(PlaceResponse.fromEntity(place))
                    .verdict(rating.map(UserPlaceEntity::getVerdict).orElse(null))
                    .note(rating.map(UserPlaceEntity::getNote).orElse(null))
                    .tripId(tripId)
                    .dayNumbers(new ArrayList<>(days.get(place.getId())))
                    .updatedAt(rating.map(UserPlaceEntity::getUpdatedAt).orElse(null))
                    .build());
        }
        return result;
    }

    @Transactional
    public PlaceRatingResponse rate(String userId, String tripId, String placeId, PlaceRatingRequest request) {
        TripEntity trip = tripService.getOwnedTrip(userId, tripId);
        if (tripClock.phase(trip) != TripPhase.AFTER) {
            throw new AppException(ErrorCode.TRIP_NOT_ENDED, "Places can be rated once the trip has ended");
        }
        PlaceEntity place = placeInTrip(tripId, placeId);
        UserPlaceEntity rating = userPlaceRepository.findByUserIdAndPlaceId(userId, placeId)
                .orElseGet(() -> UserPlaceEntity.builder().userId(userId).place(place).build());
        rating.setTripId(tripId);
        rating.setVerdict(request.getVerdict());
        rating.setNote(request.getNote() == null || request.getNote().isBlank() ? null : request.getNote().strip());
        UserPlaceEntity saved = userPlaceRepository.save(rating);
        log.info("User ID={} rated place ID={} {}", userId, placeId, saved.getVerdict());
        return toResponse(saved);
    }

    @Transactional
    public void delete(String userId, String tripId, String placeId) {
        tripService.getOwnedTrip(userId, tripId);
        userPlaceRepository.findByUserIdAndPlaceId(userId, placeId).ifPresent(entity -> {
            if (!entity.isSaved()) {
                userPlaceRepository.delete(entity);
            } else {
                entity.setVerdict(null);
                entity.setNote(null);
                entity.setTripId(null);
                userPlaceRepository.save(entity);
            }
        });
    }

    @Transactional(readOnly = true)
    public List<PlaceRatingResponse> myRatings(String userId) {
        return userPlaceRepository.findByUserIdAndVerdictIsNotNullOrderByUpdatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    private PlaceEntity placeInTrip(String tripId, String placeId) {
        return activityRepository.findWithPlacesByTripId(tripId).stream()
                .map(ActivityEntity::getPlace)
                .filter(p -> p != null && p.getId().equals(placeId))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND,
                        "Place " + placeId + " is not in this trip's itinerary"));
    }

    private PlaceRatingResponse toResponse(UserPlaceEntity r) {
        return PlaceRatingResponse.builder()
                .place(PlaceResponse.fromEntity(r.getPlace()))
                .verdict(r.getVerdict())
                .note(r.getNote())
                .tripId(r.getTripId())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
