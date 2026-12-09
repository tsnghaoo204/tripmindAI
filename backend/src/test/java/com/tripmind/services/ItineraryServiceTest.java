package com.tripmind.services;

import com.tripmind.domains.requests.CreateActivityRequest;
import com.tripmind.domains.requests.UpdateActivityRequest;
import com.tripmind.domains.responses.ActivityResponse;
import com.tripmind.domains.responses.ItineraryDayResponse;
import com.tripmind.domains.responses.ItineraryResponse;
import com.tripmind.entities.ActivityEntity;
import com.tripmind.entities.ItineraryDayEntity;
import com.tripmind.entities.PlaceEntity;
import com.tripmind.entities.TripEntity;
import com.tripmind.entities.UserEntity;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.ActivityStatus;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.ActivityAlternativeRepository;
import com.tripmind.repositories.ActivityRepository;
import com.tripmind.repositories.ItineraryDayRepository;
import com.tripmind.repositories.PlaceRepository;
import com.tripmind.repositories.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItineraryServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private ItineraryDayRepository itineraryDayRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private PlaceAdoptionService placeAdoptionService;

    @Mock
    private CostEstimator costEstimator;

    @Mock
    private ActivityAlternativeRepository alternativeRepository;

    @Mock
    private ActivityAlternativeService alternativeService;

    @Spy
    private DistanceService distanceService = new DistanceService();

    @InjectMocks
    private ItineraryServiceImpl itineraryService;

    private UserEntity user;
    private TripEntity trip;
    private ItineraryDayEntity day1;
    private PlaceEntity placeA;
    private PlaceEntity placeB;

    @BeforeEach
    void setUp() {
        user = UserEntity.builder().id("USER0000001").email("user@tripmind.ai").name("User").build();
        trip = TripEntity.builder().id("TRIP0000010").user(user).name("Du lịch Đà Nẵng").currency("VND").build();
        day1 = ItineraryDayEntity.builder().id("DAY0000100").trip(trip).dayNumber((short) 1).date(LocalDate.now()).build();

        placeA = PlaceEntity.builder()
                .id("PLACE0000501")
                .name("Cầu Rồng")
                .latitude(new BigDecimal("16.0610"))
                .longitude(new BigDecimal("108.2274"))
                .build();

        placeB = PlaceEntity.builder()
                .id("PLACE0000502")
                .name("Bãi biển Mỹ Khê")
                .latitude(new BigDecimal("16.0592"))
                .longitude(new BigDecimal("108.2435"))
                .build();
    }

    @Test
    @DisplayName("Thêm hoạt động 09:00 vào ngày có 15:00 và 18:00 thì nó lên đầu, không nằm cuối")
    void addedActivityIsPlacedByStartTime() {
        ActivityEntity checkIn = ActivityEntity.builder().id("ACT0000001").itineraryDay(day1).orderIndex((short) 0)
                .title("Nhận phòng").activityType(ActivityType.ACCOMMODATION).startTime(java.time.LocalTime.of(15, 0)).build();
        ActivityEntity dinner = ActivityEntity.builder().id("ACT0000002").itineraryDay(day1).orderIndex((short) 1)
                .title("Ăn tối").activityType(ActivityType.FOOD).startTime(java.time.LocalTime.of(18, 0)).build();
        ActivityEntity[] added = new ActivityEntity[1];

        when(tripRepository.findByIdAndUserId("TRIP0000010", "USER0000001")).thenReturn(Optional.of(trip));
        when(itineraryDayRepository.findById("DAY0000100")).thenReturn(Optional.of(day1));
        when(activityRepository.findMaxOrderIndexByItineraryDayId("DAY0000100")).thenReturn((short) 1);
        when(activityRepository.save(any(ActivityEntity.class))).thenAnswer(i -> {
            added[0] = i.getArgument(0);
            added[0].setId("ACT0000003");
            return added[0];
        });
        when(activityRepository.findByItineraryDayIdOrderByOrderIndexAsc("DAY0000100"))
                .thenAnswer(i -> new java.util.ArrayList<>(List.of(checkIn, dinner, added[0])));

        ActivityResponse response = itineraryService.addActivity("USER0000001", "TRIP0000010",
                CreateActivityRequest.builder().dayId("DAY0000100").title("Cà phê sáng")
                        .activityType(ActivityType.FOOD).startTime(java.time.LocalTime.of(9, 0)).build());

        assertThat(response.getOrderIndex()).isEqualTo((short) 0);
        assertThat(checkIn.getOrderIndex()).isEqualTo((short) 1);
        assertThat(dinner.getOrderIndex()).isEqualTo((short) 2);
    }

    @Test
    @DisplayName("Should get full itinerary with calculated distance between spots")
    void shouldGetFullItineraryWithDistances() {
        ActivityEntity act1 = ActivityEntity.builder()
                .id("ACT0000001")
                .itineraryDay(day1)
                .orderIndex((short) 0)
                .title("Check-in Cầu Rồng")
                .place(placeA)
                .activityType(ActivityType.SIGHTSEEING)
                .build();

        ActivityEntity act2 = ActivityEntity.builder()
                .id("ACT0000002")
                .itineraryDay(day1)
                .orderIndex((short) 1)
                .title("Tắm biển Mỹ Khê")
                .place(placeB)
                .activityType(ActivityType.SIGHTSEEING)
                .transportationMode("MOTORBIKE")
                .build();

        when(tripRepository.findByIdAndUserId("TRIP0000010", "USER0000001")).thenReturn(Optional.of(trip));
        when(itineraryDayRepository.findByTripIdOrderByDayNumberAsc("TRIP0000010")).thenReturn(List.of(day1));
        when(activityRepository.findWithPlacesByTripId("TRIP0000010")).thenReturn(List.of(act1, act2));

        ItineraryResponse response = itineraryService.getItinerary("USER0000001", "TRIP0000010");

        assertThat(response).isNotNull();
        assertThat(response.getDays()).hasSize(1);
        ItineraryDayResponse dayRes = response.getDays().get(0);
        assertThat(dayRes.getActivities()).hasSize(2);

        ActivityResponse firstAct = dayRes.getActivities().get(0);
        assertThat(firstAct.getDistanceToNextMeters()).isNotNull();
        assertThat(firstAct.getDistanceToNextMeters()).isGreaterThan(1500L);
        assertThat(firstAct.getFormattedDistanceToNext()).contains("km");

        ActivityResponse secondAct = dayRes.getActivities().get(1);
        assertThat(secondAct.getDistanceToNextMeters()).isNull(); // Last activity has no next
    }

    @Test
    @DisplayName("Should add activity with auto-incremented orderIndex")
    void shouldAddActivitySuccessfully() {
        CreateActivityRequest request = CreateActivityRequest.builder()
                .dayId("DAY0000100")
                .title("Ăn bánh mì")
                .activityType(ActivityType.FOOD)
                .estimatedCost(30000L)
                .build();

        when(tripRepository.findByIdAndUserId("TRIP0000010", "USER0000001")).thenReturn(Optional.of(trip));
        when(itineraryDayRepository.findById("DAY0000100")).thenReturn(Optional.of(day1));
        when(activityRepository.findMaxOrderIndexByItineraryDayId("DAY0000100")).thenReturn((short) 2);
        when(activityRepository.save(any(ActivityEntity.class))).thenAnswer(i -> {
            ActivityEntity saved = i.getArgument(0);
            saved.setId("ACT0000099");
            return saved;
        });

        ActivityResponse response = itineraryService.addActivity("USER0000001", "TRIP0000010", request);

        assertThat(response).isNotNull();
        assertThat(response.getOrderIndex()).isEqualTo((short) 3); // 2 + 1
        assertThat(response.getTitle()).isEqualTo("Ăn bánh mì");
        verify(activityRepository).save(any(ActivityEntity.class));
    }

    @Test
    @DisplayName("Trip of another user is reported as not found (BR-104), never forbidden")
    void shouldReturnNotFoundWhenAccessingOtherUserTrip() {
        when(tripRepository.findByIdAndUserId("TRIP0000010", "USER0000999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itineraryService.getItinerary("USER0000999", "TRIP0000010"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
    }

    @Test
    @DisplayName("Reorder list with a duplicated id is rejected with REORDER_SET_MISMATCH (BR-205)")
    void shouldRejectDuplicateIdsInReorder() {
        ActivityEntity act1 = ActivityEntity.builder().id("ACT0000001").itineraryDay(day1).orderIndex((short) 0).title("Act 1").build();
        ActivityEntity act2 = ActivityEntity.builder().id("ACT0000002").itineraryDay(day1).orderIndex((short) 1).title("Act 2").build();
        when(itineraryDayRepository.findByIdAndUserId("DAY0000100", "USER0000001")).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByOrderIndexAsc("DAY0000100")).thenReturn(List.of(act1, act2));

        assertThatThrownBy(() -> itineraryService.reorderActivities("USER0000001", "DAY0000100", List.of("ACT0000001", "ACT0000001")))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REORDER_SET_MISMATCH);
        verify(activityRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("End time before start time is rejected (BR-206)")
    void shouldRejectEndBeforeStart() {
        CreateActivityRequest request = CreateActivityRequest.builder()
                .dayId("DAY0000100").title("Bao tang").activityType(ActivityType.SIGHTSEEING)
                .startTime(java.time.LocalTime.of(10, 0)).endTime(java.time.LocalTime.of(9, 0))
                .build();
        when(tripRepository.findByIdAndUserId("TRIP0000010", "USER0000001")).thenReturn(Optional.of(trip));
        when(itineraryDayRepository.findById("DAY0000100")).thenReturn(Optional.of(day1));

        assertThatThrownBy(() -> itineraryService.addActivity("USER0000001", "TRIP0000010", request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_TIME_RANGE);
    }

    @Test
    @DisplayName("Skipping an activity requires a reason (FR-1004)")
    void shouldRequireSkipReason() {
        ActivityEntity act = ActivityEntity.builder().id("ACT0000001").itineraryDay(day1).orderIndex((short) 0).title("Act").build();
        when(activityRepository.findByIdAndUserId("ACT0000001", "USER0000001")).thenReturn(Optional.of(act));

        assertThatThrownBy(() -> itineraryService.updateActivity("USER0000001", "ACT0000001",
                UpdateActivityRequest.builder().status(ActivityStatus.SKIPPED).build()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("Should reorder activities correctly")
    void shouldReorderActivities() {
        ActivityEntity act1 = ActivityEntity.builder().id("ACT0000001").itineraryDay(day1).orderIndex((short) 0).title("Act 1").build();
        ActivityEntity act2 = ActivityEntity.builder().id("ACT0000002").itineraryDay(day1).orderIndex((short) 1).title("Act 2").build();

        when(itineraryDayRepository.findByIdAndUserId("DAY0000100", "USER0000001")).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByOrderIndexAsc("DAY0000100")).thenReturn(new ArrayList<>(List.of(act1, act2)));

        ItineraryDayResponse response = itineraryService.reorderActivities("USER0000001", "DAY0000100", List.of("ACT0000002", "ACT0000001"));

        assertThat(response).isNotNull();
        assertThat(act2.getOrderIndex()).isEqualTo((short) 0);
        assertThat(act1.getOrderIndex()).isEqualTo((short) 1);
    }

    @Test
    @DisplayName("Should delete activity and reindex remaining items")
    void shouldDeleteActivityAndReindex() {
        ActivityEntity act1 = ActivityEntity.builder().id("ACT0000001").itineraryDay(day1).orderIndex((short) 0).title("Act 1").build();
        ActivityEntity act2 = ActivityEntity.builder().id("ACT0000002").itineraryDay(day1).orderIndex((short) 1).title("Act 2").build();

        when(activityRepository.findByIdAndUserId("ACT0000001", "USER0000001")).thenReturn(Optional.of(act1));
        when(activityRepository.findByItineraryDayIdOrderByOrderIndexAsc("DAY0000100")).thenReturn(List.of(act2));

        itineraryService.deleteActivity("USER0000001", "ACT0000001");

        verify(activityRepository).delete(act1);
        verify(activityRepository).flush();
        assertThat(act2.getOrderIndex()).isEqualTo((short) 0);
        verify(activityRepository).saveAll(any());
    }
}
