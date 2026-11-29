package com.tripmind.services;

import com.tripmind.domains.responses.PlaceResponse;
import com.tripmind.domains.responses.SavedPlaceResponse;
import com.tripmind.entities.PlaceEntity;
import com.tripmind.entities.UserPlaceEntity;
import com.tripmind.enums.PlaceAdoption;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.PlaceRepository;
import com.tripmind.repositories.UserPlaceRepository;
import com.tripmind.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SavedPlaceServiceImpl implements SavedPlaceService {

    private final UserPlaceRepository userPlaceRepository;
    private final PlaceRepository placeRepository;
    private final UserRepository userRepository;
    private final PlaceAdoptionService placeAdoptionService;

    @Override
    @Transactional
    public SavedPlaceResponse savePlace(String userId, String placeId) {
        if (!userRepository.existsById(userId)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found with id: " + userId);
        }

        PlaceEntity place = placeRepository.findById(placeId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Place not found with id: " + placeId));

        Optional<UserPlaceEntity> existing = userPlaceRepository.findByUserIdAndPlaceId(userId, placeId);
        if (existing.isPresent()) {
            UserPlaceEntity entity = existing.get();
            if (!entity.isSaved()) {
                entity.setSaved(true);
                entity.setSavedAt(Instant.now());
                entity = userPlaceRepository.save(entity);
            }
            return toResponse(entity);
        }

        UserPlaceEntity entity = UserPlaceEntity.builder()
                .userId(userId)
                .place(place)
                .saved(true)
                .savedAt(Instant.now())
                .build();

        UserPlaceEntity saved = userPlaceRepository.save(entity);
        log.info("User ID={} saved place ID={} ({})", userId, placeId, place.getName());

        return toResponse(saved);
    }

    @Override
    @Transactional
    public SavedPlaceResponse saveExternalPlace(String userId, String provider, String externalId) {
        PlaceEntity place = placeAdoptionService.resolve(null, provider, externalId, PlaceAdoption.SAVED);
        return savePlace(userId, place.getId());
    }

    @Override
    @Transactional
    public void unsavePlace(String userId, String placeId) {
        userPlaceRepository.findByUserIdAndPlaceId(userId, placeId).ifPresent(entity -> {
            if (entity.getVerdict() == null) {
                userPlaceRepository.delete(entity);
            } else {
                entity.setSaved(false);
                entity.setSavedAt(null);
                userPlaceRepository.save(entity);
            }
        });
        log.info("User ID={} unsaved place ID={}", userId, placeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedPlaceResponse> getSavedPlaces(String userId) {
        return userPlaceRepository.findByUserIdAndSavedTrueOrderBySavedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isPlaceSaved(String userId, String placeId) {
        return userPlaceRepository.existsByUserIdAndPlaceIdAndSavedTrue(userId, placeId);
    }

    private SavedPlaceResponse toResponse(UserPlaceEntity entity) {
        return SavedPlaceResponse.builder()
                .id(entity.getId())
                .place(PlaceResponse.fromEntity(entity.getPlace()))
                .createdAt(entity.getSavedAt() != null ? entity.getSavedAt() : entity.getCreatedAt())
                .build();
    }
}
