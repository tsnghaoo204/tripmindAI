package com.tripmind.services.ai;

import com.tripmind.domains.proposals.ProposalChange.PlaceRef;
import com.tripmind.domains.proposals.ProposalChange;
import com.tripmind.domains.proposals.ProposalChange.Add;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItineraryNightsTest {

    private static Add lodging(int day, PlaceRef place) {
        return new Add(day, "Nhận phòng homestay", ActivityType.ACCOMMODATION, place, LocalTime.of(18, 30), null,
                1_200_000L, CostSource.AI, null, null);
    }

    private static Add food(int day) {
        return new Add(day, "Ăn tối", ActivityType.FOOD, null, LocalTime.of(19, 0), LocalTime.of(20, 0),
                400_000L, CostSource.AI, null, null);
    }

    private static long nights(List<ProposalChange> changes, int day) {
        return changes.stream().filter(c -> c instanceof Add a && a.dayNumber() == day
                && a.activityType() == ActivityType.ACCOMMODATION).count();
    }

    @Test
    @DisplayName("Chuyến 3 ngày 2 đêm chỉ có nơi ở đêm 1: bổ sung đêm 2 cùng nơi, cùng giá; ngày cuối không thêm")
    void fillsMissingNight() {
        PlaceRef home = new PlaceRef("GOOGLE", "home-1", "DaLat TruLy Home", null, null, null);
        List<ProposalChange> changes = new ArrayList<>(List.of(lodging(1, home), food(2), food(3)));

        ItineraryGenerationService.fillMissingNights(changes, 3);

        assertThat(nights(changes, 1)).isEqualTo(1);
        assertThat(nights(changes, 2)).isEqualTo(1);
        assertThat(nights(changes, 3)).isZero();
        Add added = (Add) changes.get(changes.size() - 1);
        assertThat(added.place()).isEqualTo(home);
        assertThat(added.estimatedCost()).isEqualTo(1_200_000L);
        assertThat(added.endTime()).isNull();
    }

    @Test
    @DisplayName("Không có nơi ở nào thì không tự bịa; đủ đêm thì không thêm")
    void noLodgingOrComplete() {
        List<ProposalChange> none = new ArrayList<>(List.of(food(1), food(2)));
        ItineraryGenerationService.fillMissingNights(none, 3);
        assertThat(none).hasSize(2);

        PlaceRef a = new PlaceRef("GOOGLE", "a", "A", null, null, null);
        List<ProposalChange> full = new ArrayList<>(List.of(lodging(1, a), lodging(2, a)));
        ItineraryGenerationService.fillMissingNights(full, 3);
        assertThat(full).hasSize(2);
    }

    @Test
    @DisplayName("Đêm đi xe khách đêm (xuất phát 18:00, không đến trong ngày) thì không thêm nơi ở")
    void skipsOvernightBusNight() {
        PlaceRef home = new PlaceRef("GOOGLE", "home-1", "Le House", null, null, null);
        Add bus = new Add(1, "Xe khách Hà Nội - Đà Lạt", ActivityType.TRANSPORT, null, LocalTime.of(18, 0), null,
                2_000_000L, CostSource.AI, null, null);
        List<ProposalChange> changes = new ArrayList<>(List.of(bus, lodging(2, home)));

        ItineraryGenerationService.fillMissingNights(changes, 4);

        assertThat(nights(changes, 1)).isZero();
        assertThat(nights(changes, 2)).isEqualTo(1);
        assertThat(nights(changes, 3)).isEqualTo(1);
    }

    @Test
    @DisplayName("Hoạt động được xếp theo ngày rồi theo giờ bắt đầu")
    void sortsByDayAndTime() {
        Add checkIn = new Add(2, "Nhận phòng", ActivityType.ACCOMMODATION, null, LocalTime.of(8, 30), null,
                0L, CostSource.AI, null, null);
        Add sunrise = new Add(2, "Săn mây", ActivityType.SIGHTSEEING, null, LocalTime.of(5, 30), null,
                0L, CostSource.AI, null, null);
        Add bus = new Add(1, "Xe khách", ActivityType.TRANSPORT, null, LocalTime.of(18, 0), null,
                0L, CostSource.AI, null, null);
        List<ProposalChange> changes = new ArrayList<>(List.of(checkIn, sunrise, bus));

        ItineraryGenerationService.sortByDayAndTime(changes);

        assertThat(changes).containsExactly(bus, sunrise, checkIn);
    }
}
