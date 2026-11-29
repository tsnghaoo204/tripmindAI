package com.tripmind.repositories;

import com.tripmind.entities.TripEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripRepository extends JpaRepository<TripEntity, String> {

    List<TripEntity> findByUserIdOrderByStartDateDesc(String userId);

    Optional<TripEntity> findByIdAndUserId(String id, String userId);

    /** {@code SELECT ... FOR UPDATE} dòng chuyến: tuần tự hoá áp dụng / hoàn tác đề xuất trên cùng chuyến. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TripEntity t WHERE t.id = :id AND t.user.id = :userId")
    Optional<TripEntity> findByIdAndUserIdForUpdate(@Param("id") String id, @Param("userId") String userId);

    /**
     * Số ngày "đã lên lịch" của từng chuyến: ngày có ít nhất {@code minActivities} hoạt động.
     * Trả {@code [tripId, count]}; chuyến không có ngày nào đủ thì không có dòng.
     */
    @Query("""
            SELECT d.trip.id, COUNT(d) FROM ItineraryDayEntity d
            WHERE d.trip.id IN :tripIds
              AND (SELECT COUNT(a) FROM ActivityEntity a WHERE a.itineraryDay = d) >= :minActivities
            GROUP BY d.trip.id
            """)
    List<Object[]> countPlannedDays(@Param("tripIds") List<String> tripIds, @Param("minActivities") long minActivities);
}
