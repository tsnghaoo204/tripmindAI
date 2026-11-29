package com.tripmind.repositories;

import com.tripmind.entities.ChecklistItemEntity;
import com.tripmind.enums.ChecklistKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChecklistItemRepository extends JpaRepository<ChecklistItemEntity, String> {

    List<ChecklistItemEntity> findByTripIdOrderByKindAscOrderIndexAscIdAsc(String tripId);

    List<ChecklistItemEntity> findByTripIdAndKindOrderByOrderIndexAscIdAsc(String tripId, ChecklistKind kind);

    @Query("SELECT c FROM ChecklistItemEntity c WHERE c.id = :id AND c.trip.user.id = :userId")
    Optional<ChecklistItemEntity> findByIdAndUserId(@Param("id") String id, @Param("userId") String userId);

    @Query("SELECT COALESCE(MAX(c.orderIndex), -1) FROM ChecklistItemEntity c WHERE c.trip.id = :tripId AND c.kind = :kind")
    short maxOrderIndex(@Param("tripId") String tripId, @Param("kind") ChecklistKind kind);
}
