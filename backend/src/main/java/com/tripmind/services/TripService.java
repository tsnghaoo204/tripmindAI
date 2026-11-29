package com.tripmind.services;

import com.tripmind.domains.requests.CreateTripRequest;
import com.tripmind.domains.requests.UpdateTripRequest;
import com.tripmind.domains.responses.TripResponse;
import com.tripmind.entities.TripEntity;
import com.tripmind.enums.TripPhase;

import java.util.List;

public interface TripService {

    TripResponse createTrip(String userId, CreateTripRequest request);

    TripResponse getTrip(String userId, String tripId);

    /** {@code phase = null} trả mọi chuyến. */
    List<TripResponse> getTrips(String userId, TripPhase phase);

    TripResponse updateTrip(String userId, String tripId, UpdateTripRequest request);

    TripResponse updatePhase(String userId, String tripId, TripPhase phase);

    void deleteTrip(String userId, String tripId);

    /**
     * Chuyến của đúng người gọi. Không có hoặc không phải của mình đều ném {@code 404}
     * (BR-104) — mọi dịch vụ khác cần kiểm sở hữu chuyến đều đi qua đây.
     */
    TripEntity getOwnedTrip(String userId, String tripId);
}
