package com.tripmind.repositories;

import com.tripmind.entities.UserPlaceEntity;
import com.tripmind.enums.PlaceVerdict;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserPlaceRepository extends JpaRepository<UserPlaceEntity, String> {

    Optional<UserPlaceEntity> findByUserIdAndPlaceId(String userId, String placeId);

    List<UserPlaceEntity> findByUserIdAndSavedTrueOrderBySavedAtDesc(String userId);

    boolean existsByUserIdAndPlaceIdAndSavedTrue(String userId, String placeId);

    List<UserPlaceEntity> findByUserIdAndVerdictIsNotNullOrderByUpdatedAtDesc(String userId);

    List<UserPlaceEntity> findByUserIdAndVerdictOrderByUpdatedAtDesc(String userId, PlaceVerdict verdict, Pageable pageable);

    List<UserPlaceEntity> findByUserIdAndVerdict(String userId, PlaceVerdict verdict);
}
