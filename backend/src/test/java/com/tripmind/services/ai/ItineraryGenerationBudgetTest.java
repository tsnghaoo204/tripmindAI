package com.tripmind.services.ai;

import com.tripmind.domains.proposals.ProposalChange;
import com.tripmind.domains.proposals.ProposalChange.Add;
import com.tripmind.entities.TripEntity;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItineraryGenerationBudgetTest {

    @Test
    @DisplayName("Tổng dự toán vượt quá 3 triệu so với ngân sách sẽ được kẹp lại còn vượt 1-3 triệu VND")
    void capsExcessiveVndOverrunBetweenOneAndThreeMillion() {
        TripEntity trip = TripEntity.builder()
                .id("TRIP0000001")
                .budget(5_000_000L)
                .currency("VND")
                .startDate(LocalDate.of(2026, 11, 26))
                .endDate(LocalDate.of(2026, 12, 2))
                .travelers((short) 4)
                .build();

        List<ProposalChange> changes = new ArrayList<>();
        // 6 đêm lưu trú: 6 x 1.000.000 = 6.000.000
        for (int day = 1; day <= 6; day++) {
            changes.add(add(day, "Khách sạn", ActivityType.ACCOMMODATION, 1_000_000L));
        }
        // 12 bữa ăn: 12 x 500.000 = 6.000.000
        for (int day = 1; day <= 6; day++) {
            changes.add(add(day, "Ăn trưa", ActivityType.FOOD, 500_000L));
            changes.add(add(day, "Ăn tối", ActivityType.FOOD, 500_000L));
        }
        // 5 điểm tham quan: 5 x 300.000 = 1.500.000 + 2 chặng xe 300.000 = 600.000 + 1 điểm miễn phí = 0
        for (int day = 1; day <= 5; day++) {
            changes.add(add(day, "Tham quan", ActivityType.SIGHTSEEING, 300_000L));
        }
        changes.add(add(1, "Xe đi", ActivityType.TRANSPORT, 300_000L));
        changes.add(add(7, "Xe về", ActivityType.TRANSPORT, 300_000L));
        changes.add(add(7, "Dạo biển", ActivityType.SIGHTSEEING, 0L));

        List<ProposalChange> adjusted = ItineraryGenerationService.capBudgetOverrun(changes, trip);
        long total = sumCost(adjusted);

        assertThat(total).isBetween(6_000_000L, 8_000_000L);
        assertThat(adjusted.get(adjusted.size() - 1)).isInstanceOfSatisfying(Add.class,
                free -> assertThat(free.estimatedCost()).isZero());
    }

    @Test
    @DisplayName("Tổng dự toán nằm trong ngân sách hoặc chỉ vượt <= 3 triệu thì giữ nguyên")
    void leavesReasonableOverrunOrWithinBudgetUntouched() {
        TripEntity trip = TripEntity.builder()
                .id("TRIP0000002")
                .budget(5_000_000L)
                .currency("VND")
                .startDate(LocalDate.of(2026, 11, 26))
                .endDate(LocalDate.of(2026, 11, 28))
                .travelers((short) 2)
                .build();

        List<ProposalChange> withinLimit = List.of(
                add(1, "Khách sạn", ActivityType.ACCOMMODATION, 2_500_000L),
                add(1, "Ăn tối", ActivityType.FOOD, 4_000_000L));

        List<ProposalChange> result = ItineraryGenerationService.capBudgetOverrun(withinLimit, trip);
        assertThat(sumCost(result)).isEqualTo(6_500_000L);
    }

    @Test
    @DisplayName("Chuyến không đặt ngân sách thì giữ nguyên ước tính")
    void ignoresWhenNoBudget() {
        TripEntity trip = TripEntity.builder()
                .id("TRIP0000003")
                .budget(null)
                .currency("VND")
                .startDate(LocalDate.of(2026, 11, 26))
                .endDate(LocalDate.of(2026, 11, 28))
                .travelers((short) 2)
                .build();

        List<ProposalChange> changes = List.of(add(1, "Resort", ActivityType.ACCOMMODATION, 15_000_000L));
        assertThat(sumCost(ItineraryGenerationService.capBudgetOverrun(changes, trip))).isEqualTo(15_000_000L);
    }

    private static Add add(int day, String title, ActivityType type, Long cost) {
        return new Add(day, title, type, null, null, null, cost, CostSource.AI, null, null);
    }

    private static long sumCost(List<ProposalChange> changes) {
        return changes.stream()
                .mapToLong(c -> c instanceof Add a && a.estimatedCost() != null ? a.estimatedCost() : 0L)
                .sum();
    }
}
