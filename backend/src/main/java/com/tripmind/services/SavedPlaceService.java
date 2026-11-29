package com.tripmind.services;

import com.tripmind.domains.responses.SavedPlaceResponse;

import java.util.List;

public interface SavedPlaceService {

    SavedPlaceResponse savePlace(String userId, String placeId);

    /** Lưu một kết quả tìm kiếm chưa có trong CSDL; địa điểm được nạp với {@code adopted_via = SAVED}. */
    SavedPlaceResponse saveExternalPlace(String userId, String provider, String externalId);

    void unsavePlace(String userId, String placeId);

    List<SavedPlaceResponse> getSavedPlaces(String userId);

    boolean isPlaceSaved(String userId, String placeId);
}
