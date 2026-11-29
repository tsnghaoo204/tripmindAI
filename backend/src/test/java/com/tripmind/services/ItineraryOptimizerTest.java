package com.tripmind.services;

import com.tripmind.services.ItineraryOptimizer.Stop;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItineraryOptimizerTest {

    private final ItineraryOptimizer optimizer = new ItineraryOptimizer(new DistanceService());

    @Test
    @DisplayName("Lộ trình chạy lòng vòng được sắp lại ngắn hơn, điểm đầu ngày giữ nguyên")
    void shortensZigZag() {
        // Bốn điểm trên một đường thẳng, thứ tự hiện tại 0 → 3 → 1 → 2.
        List<Stop> stops = List.of(
                new Stop("ACT0000001", 16.00, 108.00, false),
                new Stop("ACT0000004", 16.03, 108.00, false),
                new Stop("ACT0000002", 16.01, 108.00, false),
                new Stop("ACT0000003", 16.02, 108.00, false));

        ItineraryOptimizer.Result result = optimizer.optimize(stops);

        assertThat(result.order()).containsExactly("ACT0000001", "ACT0000002", "ACT0000003", "ACT0000004");
        assertThat(result.optimizedMeters()).isLessThan(result.currentMeters());
        assertThat(result.improvement()).isGreaterThan(0.3);
    }

    @Test
    @DisplayName("Hoạt động có giờ cố định và hoạt động không có toạ độ giữ nguyên vị trí")
    void anchorsStayInPlace() {
        List<Stop> stops = List.of(
                new Stop("ACT0000001", 16.00, 108.00, false),
                new Stop("ACT0000002", 16.05, 108.00, false),
                new Stop("ACT0000003", 16.01, 108.00, false),
                new Stop("ACT0000009", 16.10, 108.00, true),
                new Stop("ACT0000008", null, null, false),
                new Stop("ACT0000005", 16.20, 108.00, false));

        List<String> order = optimizer.optimize(stops).order();

        assertThat(order).containsExactly("ACT0000001", "ACT0000003", "ACT0000002", "ACT0000009", "ACT0000008", "ACT0000005");
    }
}
