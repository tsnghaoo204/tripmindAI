package com.tripmind.entities;

import com.tripmind.domains.models.GroupProfile;
import com.tripmind.domains.models.TravelPlan;
import com.tripmind.entities.id.PrefixedId;
import com.tripmind.enums.BudgetPreference;
import com.tripmind.enums.TravelStyle;
import com.tripmind.enums.TripPhase;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trips")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripEntity {

    @Id
    @PrefixedId(prefix = "TRIP", sequence = "seq_trips")
    @Column(length = 20)
    private String id;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "destination_id", nullable = false)
    private DestinationEntity destination;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    // SMALLINT trong schema, giong day_number va order_index.
    @Column(nullable = false)
    @Builder.Default
    private short travelers = 1;

    private Long budget;

    // CHAR(3) chu khong phai VARCHAR(3): quy uoc tien te cua ADS-20 §1.2. Thieu dong nay
    // thi Hibernate cho doi varchar va `ddl-auto: validate` chan app khoi dong.
    @Column(nullable = false, length = 3, columnDefinition = "char(3)")
    @JdbcTypeCode(SqlTypes.CHAR)
    @Builder.Default
    private String currency = "VND";

    @Enumerated(EnumType.STRING)
    @Column(name = "travel_style", length = 16)
    private TravelStyle travelStyle;

    @Enumerated(EnumType.STRING)
    @Column(name = "budget_preference", length = 16)
    private BudgetPreference budgetPreference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "preferences_json", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> preferences = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "group_profile", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private GroupProfile groupProfile = GroupProfile.empty();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "travel_plan", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private TravelPlan travelPlan = TravelPlan.empty();

    /** Giai đoạn do người dùng đặt tay; NULL thì suy từ ngày ({@code TripClock}). */
    @Enumerated(EnumType.STRING)
    @Column(name = "phase_override", length = 8)
    private TripPhase phaseOverride;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC")
    @Builder.Default
    private List<ItineraryDayEntity> days = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Số ngày của chuyến, tính cả ngày đầu và ngày cuối. */
    public int lengthInDays() {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }
}
