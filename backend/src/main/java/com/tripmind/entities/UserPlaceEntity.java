package com.tripmind.entities;

import com.tripmind.entities.id.PrefixedId;
import com.tripmind.enums.PlaceVerdict;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * Tương tác của người dùng với một địa điểm: gộp lưu yêu thích ({@code isSaved}) và
 * đánh giá sau chuyến đi ({@code verdict}, {@code note}) theo cặp duy nhất {@code (user_id, place_id)}.
 */
@Entity
@Table(name = "user_places", uniqueConstraints = {
        @UniqueConstraint(name = "uq_user_places_user_place", columnNames = {"user_id", "place_id"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPlaceEntity {

    @Id
    @PrefixedId(prefix = "UPLC", sequence = "seq_user_places")
    @Column(length = 20)
    private String id;

    @Column(name = "user_id", nullable = false, length = 20)
    private String userId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "place_id", nullable = false)
    private PlaceEntity place;

    @Column(name = "trip_id", length = 20)
    private String tripId;

    @Column(name = "is_saved", nullable = false)
    @Builder.Default
    private boolean saved = false;

    @Enumerated(EnumType.STRING)
    @Column(length = 8)
    private PlaceVerdict verdict;

    @Column(length = 200)
    private String note;

    @Column(name = "saved_at")
    private Instant savedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
