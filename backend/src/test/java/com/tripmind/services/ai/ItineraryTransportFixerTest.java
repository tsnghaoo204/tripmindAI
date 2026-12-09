package com.tripmind.services.ai;

import com.tripmind.domains.models.GroupProfile;
import com.tripmind.domains.proposals.ProposalChange;
import com.tripmind.domains.proposals.ProposalChange.Add;
import com.tripmind.domains.proposals.ProposalChange.PlaceRef;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import com.tripmind.services.TransportLegService;
import com.tripmind.services.TransportLegService.Leg;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItineraryTransportFixerTest {

    private static final Leg HN_DALAT = new Leg("Hà Nội", "Đà Lạt", 1480, "GOOGLE", List.of(
            new TransportLegService.ModeEstimate("BUS", 28, 32),
            new TransportLegService.ModeEstimate("CAR", 24, 28),
            new TransportLegService.ModeEstimate("FLIGHT", 5, 5.5)), null);
    private static final GroupProfile FAMILY = new GroupProfile(1, 0, null, null, null, List.of(5), null, null);

    private static Add add(int day, String title, ActivityType type, String start, String end) {
        PlaceRef place = type == ActivityType.TRANSPORT ? null
                : new PlaceRef("GOOGLE", title, title, null, null, 2);
        return new Add(day, title, type, place, start == null ? null : LocalTime.parse(start),
                end == null ? null : LocalTime.parse(end), 100_000L, CostSource.AI, null, null);
    }

    private static List<Add> day(List<ProposalChange> changes, int day) {
        return changes.stream().map(c -> (Add) c).filter(a -> a.dayNumber() == day).toList();
    }

    @Test
    @DisplayName("C1: xe khách Hà Nội → Đà Lạt 18:00 tới sau ~32 giờ; ngày 2 trên xe bị dọn, ngày 3 chỉ xếp sau giờ đến")
    void overnightBusShiftsArrival() {
        List<ProposalChange> changes = new ArrayList<>(List.of(
                add(1, "Xe khách Hà Nội - Đà Lạt", ActivityType.TRANSPORT, "18:00", null),
                add(2, "Nhận phòng homestay", ActivityType.ACCOMMODATION, "08:30", null),
                add(2, "Săn mây Cầu Đất", ActivityType.SIGHTSEEING, "05:30", "07:30"),
                add(3, "Săn mây Cầu Gỗ", ActivityType.SIGHTSEEING, "05:30", "07:30"),
                add(3, "Thác Datanla", ActivityType.SIGHTSEEING, "09:00", "11:00"),
                add(4, "Làng hoa", ActivityType.SIGHTSEEING, "09:00", "10:30"),
                add(4, "Xe khách Đà Lạt - Hà Nội", ActivityType.TRANSPORT, "14:00", null)));
        List<ItineraryGenerationService.Rejected> rejected = new ArrayList<>();

        ItineraryTransportFixer.Presence p = ItineraryTransportFixer.enforce(changes, 4, HN_DALAT, "BUS", FAMILY,
                false, false, rejected);

        // 18:00 + 32 giờ = 02:00 ngày 3; tới giữa đêm nên sáng đó không xếp gì trước 09:00
        assertThat(p.arriveDay()).isEqualTo(3);
        assertThat(p.arriveTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(p.transitNights()).containsExactly(1, 2);
        Add out = day(changes, 1).get(0);
        assertThat(out.endTime()).isNull();
        assertThat(out.notes()).contains("ngày 3", "Chặng rất dài", "trẻ nhỏ", "máy bay");
        assertThat(day(changes, 2)).isEmpty();
        assertThat(day(changes, 3)).extracting(Add::title).containsExactly("Thác Datanla");
        assertThat(rejected).extracting(ItineraryGenerationService.Rejected::reason)
                .containsExactlyInAnyOrder("IN_TRANSIT", "IN_TRANSIT", "BEFORE_ARRIVAL");
        Add ret = day(changes, 4).get(1);
        assertThat(ret.endTime()).isNull();
        assertThat(ret.notes()).contains("Về đến nơi khoảng 22:00 ngày hôm sau");
    }

    @Test
    @DisplayName("Máy bay 06:00 tới trong ngày: giờ đến được ghi, hoạt động trước giờ đến bị bỏ, nơi ở dời giờ")
    void flightSameDay() {
        List<ProposalChange> changes = new ArrayList<>(List.of(
                add(1, "Bay Hà Nội - Đà Lạt", ActivityType.TRANSPORT, "06:00", "07:50"),
                add(1, "Cà phê sáng", ActivityType.FOOD, "09:00", "10:00"),
                add(1, "Nhận phòng", ActivityType.ACCOMMODATION, "10:00", null),
                add(1, "Hồ Xuân Hương", ActivityType.SIGHTSEEING, "14:00", "16:00")));
        List<ItineraryGenerationService.Rejected> rejected = new ArrayList<>();

        ItineraryTransportFixer.Presence p = ItineraryTransportFixer.enforce(changes, 3, HN_DALAT, "AUTO", null,
                false, false, rejected);

        assertThat(p.arriveDay()).isEqualTo(1);
        assertThat(day(changes, 1).get(0).endTime()).isEqualTo(LocalTime.of(11, 30));
        assertThat(day(changes, 1)).extracting(Add::title).containsExactly("Bay Hà Nội - Đà Lạt", "Nhận phòng", "Hồ Xuân Hương");
        assertThat(day(changes, 1).get(1).startTime()).isEqualTo(LocalTime.of(12, 30));
        assertThat(rejected).extracting(ItineraryGenerationService.Rejected::reason).containsExactly("BEFORE_ARRIVAL");
    }

    @Test
    @DisplayName("Người dùng đã nhập giờ có mặt thì giữ chặng đi như mô hình ghi")
    void userArrivalKept() {
        List<ProposalChange> changes = new ArrayList<>(List.of(
                add(1, "Xe khách Hà Nội - Đà Lạt", ActivityType.TRANSPORT, "18:00", null),
                add(2, "Thác Datanla", ActivityType.SIGHTSEEING, "09:00", "11:00")));

        ItineraryTransportFixer.Presence p = ItineraryTransportFixer.enforce(changes, 3, HN_DALAT, "BUS", null,
                true, false, new ArrayList<>());

        assertThat(p.arriveDay()).isEqualTo(1);
        assertThat(changes).hasSize(2);
    }

    @Test
    @DisplayName("Ngày trọn vẹn thiếu bữa tối được bù bằng quán chưa dùng, vào khung giờ trống")
    void fillsMissingDinner() {
        List<ProposalChange> changes = new ArrayList<>(List.of(
                add(2, "Ăn trưa quán A", ActivityType.FOOD, "12:00", "13:00"),
                add(2, "Cà phê chiều", ActivityType.SIGHTSEEING, "18:00", "19:00")));
        List<PlaceRef> restaurants = List.of(
                new PlaceRef("GOOGLE", "Ăn trưa quán A", "Quán A", null, null, 2),
                new PlaceRef("GOOGLE", "r-b", "Quán chay B", null, null, 2));
        ItineraryTransportFixer.Presence presence = new ItineraryTransportFixer.Presence(2, null, 2, null, java.util.Set.of());

        ItineraryTransportFixer.fillMissingMeals(changes, 2, presence, restaurants, p -> 400_000L);

        List<Add> dinner = day(changes, 2).stream().filter(a -> a.title().startsWith("Ăn tối")).toList();
        assertThat(dinner).hasSize(1);
        assertThat(dinner.get(0).title()).isEqualTo("Ăn tối tại Quán chay B");
        assertThat(dinner.get(0).startTime()).isEqualTo(LocalTime.of(19, 0));
        assertThat(dinner.get(0).estimatedCost()).isEqualTo(400_000L);
    }

    @Test
    @DisplayName("Không bù bữa khi lúc đó chưa tới nơi hoặc đã rời đi")
    void noMealOutsidePresence() {
        List<ProposalChange> changes = new ArrayList<>();
        List<PlaceRef> restaurants = List.of(new PlaceRef("GOOGLE", "r1", "Quán 1", null, null, 1),
                new PlaceRef("GOOGLE", "r2", "Quán 2", null, null, 1));
        ItineraryTransportFixer.Presence presence = new ItineraryTransportFixer.Presence(
                1, LocalTime.of(15, 0), 2, LocalTime.of(10, 0), java.util.Set.of());

        ItineraryTransportFixer.fillMissingMeals(changes, 2, presence, restaurants, p -> null);

        assertThat(changes).extracting(c -> ((Add) c).title()).containsExactly("Ăn tối tại Quán 1");
    }

    @Test
    @DisplayName("Ghi chú nhắc 'cân nhắc đi máy bay' không biến chặng xe khách thành máy bay")
    void notesDoNotOverrideMode() {
        Add bus = new Add(1, "Di chuyển từ Hà Nội đến Đà Lạt", ActivityType.TRANSPORT, null, LocalTime.of(20, 0), null,
                3_200_000L, CostSource.AI, "Chặng dài, nên cân nhắc đi máy bay.", null);
        List<ProposalChange> changes = new ArrayList<>(List.of(bus));

        ItineraryTransportFixer.Presence p = ItineraryTransportFixer.enforce(changes, 4, HN_DALAT, "BUS", null,
                false, false, new ArrayList<>());

        assertThat(p.arriveDay()).isEqualTo(3);
    }
}
