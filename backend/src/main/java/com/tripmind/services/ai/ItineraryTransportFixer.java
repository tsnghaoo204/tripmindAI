package com.tripmind.services.ai;

import com.tripmind.domains.models.GroupProfile;
import com.tripmind.domains.proposals.ProposalChange;
import com.tripmind.domains.proposals.ProposalChange.Add;
import com.tripmind.domains.proposals.ProposalChange.PlaceRef;
import com.tripmind.enums.ActivityType;
import com.tripmind.enums.CostSource;
import com.tripmind.services.TransportLegService;
import com.tripmind.services.TransportLegService.Leg;
import com.tripmind.services.TransportLegService.ModeEstimate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Hậu kiểm lịch trình do mô hình sinh bằng dữ kiện thật (C1): giờ đến/về của chặng liên tỉnh theo bảng
 * tuyến, bỏ hoạt động rơi vào lúc còn đang trên xe, cảnh báo chặng dài, và bù bữa trưa/tối còn thiếu.
 * Các hàm tĩnh, không phụ thuộc Spring, để test trực tiếp.
 */
final class ItineraryTransportFixer {

    /** Nghỉ sau khi xuống xe/máy bay trước hoạt động đầu tiên. */
    static final int REST_AFTER_ARRIVAL_MINUTES = 60;
    /** Khoảng đệm đi lại khi dời một hoạt động vào chỗ trống. */
    private static final int MOVE_BUFFER_MINUTES = 15;
    /** Hoạt động dời giờ phải xong trước giờ này (điểm tham quan thường đóng cửa chiều tối). */
    private static final LocalTime LATEST_MOVED_END = LocalTime.of(17, 30);
    /** Bắt đầu từ giờ này trở đi thì không còn là săn mây hay ngắm bình minh. */
    private static final LocalTime SUNRISE_TOO_LATE = LocalTime.of(7, 30);
    private static final LocalTime DEFAULT_SHORT_START = LocalTime.of(6, 30);
    private static final LocalTime DEFAULT_RETURN_START = LocalTime.of(14, 0);

    private ItineraryTransportFixer() {
    }

    /**
     * Khung thời gian thực sự có mặt ở điểm đến.
     *
     * @param arriveDay   ngày (1..) tới nơi
     * @param arriveTime  giờ có mặt (đã gồm thời gian nghỉ); null = cả ngày
     * @param departDay   ngày rời đi (thường là ngày cuối)
     * @param departTime  giờ rời đi; null = cuối ngày
     * @param transitNights các đêm ngủ trên xe/tàu (không cần nơi ở)
     */
    record Presence(int arriveDay, LocalTime arriveTime, int departDay, LocalTime departTime, Set<Integer> transitNights) {
        static Presence whole(int days) {
            return new Presence(1, null, days, null, new HashSet<>());
        }
    }

    static Presence enforce(List<ProposalChange> changes, int days, Leg leg, String plannedMode, GroupProfile group,
                            boolean userArrival, boolean userDeparture, List<ItineraryGenerationService.Rejected> rejected) {
        Presence presence = Presence.whole(days);
        int outIdx = indexOf(changes, 1, true);
        int retIdx = days > 1 ? indexOf(changes, days, false) : -1;

        int arriveDay = 1;
        LocalTime arriveTime = null;
        Set<Integer> transit = new HashSet<>();

        if (outIdx >= 0) {
            Add out = (Add) changes.get(outIdx);
            Optional<ModeEstimate> est = leg == null || userArrival ? Optional.empty() : modeEstimate(leg, out, plannedMode);
            if (est.isPresent()) {
                ModeEstimate e = est.get();
                LocalTime start = out.startTime() != null ? out.startTime() : DEFAULT_SHORT_START;
                long arriveAbs = minutesOf(start) + Math.round(e.maxHours() * 60);
                arriveDay = 1 + (int) (arriveAbs / 1440);
                LocalTime arrive = roundUp15(arriveAbs % 1440);
                String note = arrivalNote(arriveDay, arrive, e, leg, group, days, out.notes());
                changes.set(outIdx, new Add(out.dayNumber(), out.title(), out.activityType(), out.place(), start,
                        arriveDay == 1 ? arrive : null, out.estimatedCost(), out.costSource(),
                        merge(out.notes(), note), out.reason()));
                arriveTime = readyAfter(arrive);
                for (int d = 1; d < arriveDay; d++) {
                    transit.add(d);
                }
            } else if (out.endTime() != null) {
                arriveTime = out.endTime();
            }
            dropBeforeArrival(changes, changes.get(outIdx), arriveDay, arriveTime, rejected);
        }

        int departDay = days;
        LocalTime departTime = null;
        retIdx = days > 1 ? indexOf(changes, days, false) : -1;
        if (retIdx >= 0 && changes.get(retIdx) != (outIdx >= 0 ? changes.get(outIdx) : null)) {
            Add ret = (Add) changes.get(retIdx);
            if (ret.dayNumber() >= arriveDay) {
                Optional<ModeEstimate> est = leg == null || userDeparture ? Optional.empty() : modeEstimate(leg, ret, plannedMode);
                LocalTime start = ret.startTime() != null ? ret.startTime() : DEFAULT_RETURN_START;
                if (est.isPresent()) {
                    ModeEstimate e = est.get();
                    long backAbs = minutesOf(start) + Math.round(e.maxHours() * 60);
                    int extraDays = (int) (backAbs / 1440);
                    LocalTime back = roundUp15(backAbs % 1440);
                    String note = extraDays == 0
                            ? null
                            : "Về đến nơi khoảng " + back + (extraDays == 1 ? " ngày hôm sau" : " sau " + extraDays + " ngày")
                            + " (đi khoảng " + e.hoursText() + ").";
                    if (e.maxHours() > TransportLegService.LONG_LEG_HOURS && !warned(ret.notes())) {
                        note = merge(note, longLegWarning(e, leg, group));
                    }
                    changes.set(retIdx, new Add(ret.dayNumber(), ret.title(), ret.activityType(), ret.place(), start,
                            extraDays == 0 ? back : null, ret.estimatedCost(), ret.costSource(),
                            merge(ret.notes(), note), ret.reason()));
                }
                departTime = start;
                dropAfterDeparture(changes, changes.get(retIdx), departTime, rejected);
            }
        }
        return new Presence(arriveDay, arriveTime, departDay, departTime, transit);
    }

    /** Ngày cuối, giờ rời đi lấy từ chặng về; ngày đầu lấy từ chặng đi (không có bảng tuyến thì theo giờ mô hình ghi). */
    private static Optional<ModeEstimate> modeEstimate(Leg leg, Add transport, String plannedMode) {
        // Tiêu đề trước, rồi phương tiện người dùng chọn, cuối cùng mới tới ghi chú: ghi chú hay nhắc phương án
        // khác ("nên cân nhắc đi máy bay") nên không được quyết định phương tiện của chặng.
        String mode = TransportLegService.detectMode(transport.title(), plannedMode);
        if (mode == null) {
            mode = TransportLegService.detectMode(transport.notes() == null ? "" : transport.notes(), null);
        }
        if (mode == null) {
            mode = leg.mode("BUS").isPresent() ? "BUS" : leg.modes().isEmpty() ? null : leg.modes().get(0).mode();
        }
        Optional<ModeEstimate> est = TransportLegService.estimateFor(leg, mode);
        return est.isPresent() ? est : leg.modes().isEmpty() ? Optional.empty() : Optional.of(leg.modes().get(0));
    }

    private static String arrivalNote(int arriveDay, LocalTime arrive, ModeEstimate e, Leg leg, GroupProfile group,
                                      int days, String existingNotes) {
        String note = "Dự kiến tới nơi khoảng " + arrive
                + (arriveDay == 1 ? "" : " ngày " + arriveDay)
                + " (" + e.label() + " khoảng " + e.hoursText() + ", "
                + leg.sourceLabel() + ").";
        if (arriveDay > days) {
            note += " Chặng đi dài hơn cả chuyến, nên đổi phương tiện hoặc kéo dài chuyến.";
        }
        if (e.maxHours() > TransportLegService.LONG_LEG_HOURS && !warned(existingNotes)) {
            note = merge(note, longLegWarning(e, leg, group));
        }
        return note;
    }

    static String longLegWarning(ModeEstimate e, Leg leg, GroupProfile group) {
        StringBuilder sb = new StringBuilder("Chặng rất dài");
        List<String> who = new ArrayList<>();
        if (group != null) {
            if (group.childAges() != null && group.childAges().stream().anyMatch(a -> a != null && a < 6)) {
                who.add("trẻ nhỏ");
            } else if (group.childrenCount() > 0 && (group.childAges() == null || group.childAges().isEmpty())) {
                who.add("trẻ em");
            }
            if (group.seniorsCount() > 0) {
                who.add("người lớn tuổi");
            }
            if (Boolean.TRUE.equals(group.motionSickness())) {
                who.add("người say xe");
            }
        }
        if (!who.isEmpty()) {
            sb.append(", vất vả với ").append(String.join(", ", who));
        }
        sb.append('.');
        if (!"FLIGHT".equals(e.mode())) {
            leg.mode("FLIGHT").ifPresent(f -> sb.append(" Đi máy bay chỉ khoảng ").append(f.hoursText())
                    .append(" kể cả ra sân bay."));
        }
        return sb.toString();
    }

    /**
     * Hoạt động xếp trước khi tới nơi: nơi ở thì dời giờ nhận phòng, điểm tham quan thì dời vào chỗ trống đầu
     * tiên sau giờ tới; không còn chỗ trống, hoặc là bữa ăn hay săn mây/bình minh đã lỡ giờ, thì bỏ.
     */
    private static void dropBeforeArrival(List<ProposalChange> changes, ProposalChange outbound, int arriveDay,
                                          LocalTime ready, List<ItineraryGenerationService.Rejected> rejected) {
        List<Add> early = new ArrayList<>();
        for (int i = 0; i < changes.size(); i++) {
            if (!(changes.get(i) instanceof Add a) || changes.get(i) == outbound) {
                continue;
            }
            boolean inTransit = a.dayNumber() < arriveDay;
            boolean tooEarly = a.dayNumber() == arriveDay && ready != null && a.startTime() != null
                    && a.startTime().isBefore(ready);
            if (!inTransit && !tooEarly) {
                continue;
            }
            if (!inTransit && a.activityType() == ActivityType.ACCOMMODATION) {
                changes.set(i, new Add(a.dayNumber(), a.title(), a.activityType(), a.place(), ready, null,
                        a.estimatedCost(), a.costSource(), a.notes(), a.reason()));
                continue;
            }
            changes.remove(i);
            i--;
            if (!inTransit && a.activityType() == ActivityType.SIGHTSEEING && !isSunrise(a)) {
                early.add(a);
                continue;
            }
            rejected.add(new ItineraryGenerationService.Rejected(a.dayNumber(), a.title(),
                    a.place() == null ? null : a.place().name(), inTransit ? "IN_TRANSIT" : "BEFORE_ARRIVAL"));
        }
        // Dời sau khi đã dọn xong, để chỗ của các mục bị bỏ cũng được tính là trống
        for (Add a : early) {
            Optional<Add> moved = moveAfter(changes, a, ready);
            if (moved.isPresent()) {
                changes.add(moved.get());
            } else {
                rejected.add(new ItineraryGenerationService.Rejected(a.dayNumber(), a.title(),
                        a.place() == null ? null : a.place().name(), "BEFORE_ARRIVAL"));
            }
        }
    }

    /**
     * Săn mây, ngắm bình minh xếp khi trời đã sáng hẳn: nơi đó vẫn đáng ghé thì giữ thành điểm tham quan thường
     * (bỏ ghi chú cũ vì nói về việc đi từ lúc trời tối); không có địa điểm, hoặc chính nó là tour săn mây, thì bỏ.
     */
    static void fixLateSunrise(List<ProposalChange> changes, List<ItineraryGenerationService.Rejected> rejected) {
        for (int i = 0; i < changes.size(); i++) {
            if (!(changes.get(i) instanceof Add a) || a.activityType() != ActivityType.SIGHTSEEING
                    || a.startTime() == null || a.startTime().isBefore(SUNRISE_TOO_LATE) || !mentionsSunrise(a.title())) {
                continue;
            }
            if (a.place() != null && !mentionsSunrise(a.place().name())) {
                changes.set(i, new Add(a.dayNumber(), "Tham quan " + a.place().name(), a.activityType(), a.place(),
                        a.startTime(), a.endTime(), a.estimatedCost(), a.costSource(), null, a.reason()));
            } else {
                rejected.add(new ItineraryGenerationService.Rejected(a.dayNumber(), a.title(),
                        a.place() == null ? null : a.place().name(), "SUNRISE_TOO_LATE"));
                changes.remove(i);
                i--;
            }
        }
    }

    private static boolean isSunrise(Add a) {
        return mentionsSunrise(a.title() + " " + a.notes());
    }

    private static boolean mentionsSunrise(String value) {
        String text = value.toLowerCase();
        return text.contains("săn mây") || text.contains("bình minh") || text.contains("mặt trời mọc");
    }

    /** Giữ nguyên thời lượng nếu đủ chỗ; chỗ trống hẹp hơn thì rút ngắn, nhưng không dưới 1 giờ. */
    private static Optional<Add> moveAfter(List<ProposalChange> changes, Add a, LocalTime ready) {
        long wanted = a.endTime() != null && a.endTime().isAfter(a.startTime())
                ? minutesOf(a.endTime()) - minutesOf(a.startTime()) : 90;
        long shortest = Math.min(wanted, 60);
        // Chưa có bữa trưa thì chừa 12:00-13:00 để bước bù bữa còn chỗ chèn
        boolean keepLunch = !hasMeal(changes, a.dayNumber(), Meal.LUNCH);
        for (long start = minutesOf(roundUp15(minutesOf(ready))); start + shortest <= minutesOf(LATEST_MOVED_END); start += 15) {
            for (long length = wanted; length >= shortest; length -= 15) {
                long end = start + length;
                if (keepLunch && start < 13 * 60 && end > 12 * 60) {
                    continue;
                }
                if (end <= minutesOf(LATEST_MOVED_END) && isFree(changes, a.dayNumber(),
                        timeOf(start - MOVE_BUFFER_MINUTES), timeOf(end + MOVE_BUFFER_MINUTES))) {
                    return Optional.of(new Add(a.dayNumber(), a.title(), a.activityType(), a.place(), timeOf(start),
                            timeOf(end), a.estimatedCost(), a.costSource(), a.notes(), a.reason()));
                }
            }
        }
        return Optional.empty();
    }

    /** Giờ nhận phòng rơi vào giữa một hoạt động khác thì lùi tới khi hoạt động đó xong. */
    static void separateCheckIn(List<ProposalChange> changes) {
        for (int i = 0; i < changes.size(); i++) {
            if (!(changes.get(i) instanceof Add a) || a.activityType() != ActivityType.ACCOMMODATION || a.startTime() == null) {
                continue;
            }
            LocalTime time = a.startTime();
            Optional<LocalTime> busyUntil = busyUntil(changes, a.dayNumber(), time);
            while (busyUntil.isPresent()) {
                time = busyUntil.get();
                busyUntil = busyUntil(changes, a.dayNumber(), time);
            }
            if (!time.equals(a.startTime())) {
                LocalTime end = a.endTime() != null && a.endTime().isAfter(time) ? a.endTime() : null;
                changes.set(i, new Add(a.dayNumber(), a.title(), a.activityType(), a.place(), time, end,
                        a.estimatedCost(), a.costSource(), a.notes(), a.reason()));
            }
        }
    }

    private static Optional<LocalTime> busyUntil(List<ProposalChange> changes, int day, LocalTime time) {
        for (ProposalChange c : changes) {
            if (c instanceof Add a && a.dayNumber() == day && a.activityType() != ActivityType.ACCOMMODATION
                    && a.startTime() != null && a.endTime() != null
                    && !a.startTime().isAfter(time) && a.endTime().isAfter(time)) {
                return Optional.of(a.endTime());
            }
        }
        return Optional.empty();
    }

    private static LocalTime timeOf(long minuteOfDay) {
        return LocalTime.of((int) (minuteOfDay / 60), (int) (minuteOfDay % 60));
    }

    private static void dropAfterDeparture(List<ProposalChange> changes, ProposalChange ret, LocalTime depart,
                                           List<ItineraryGenerationService.Rejected> rejected) {
        int lastDay = ((Add) ret).dayNumber();
        Iterator<ProposalChange> it = changes.iterator();
        while (it.hasNext()) {
            ProposalChange c = it.next();
            if (c instanceof Add a && c != ret && a.dayNumber() == lastDay && a.startTime() != null
                    && !a.startTime().isBefore(depart)) {
                rejected.add(new ItineraryGenerationService.Rejected(a.dayNumber(), a.title(),
                        a.place() == null ? null : a.place().name(), "AFTER_DEPARTURE"));
                it.remove();
            }
        }
    }

    /**
     * Ngày nào có mặt đủ trong khung bữa trưa (11:30–13:30) hay bữa tối (18:00–20:00) mà chưa có bữa chính
     * thì chèn một quán từ kho địa điểm đã duyệt, chưa dùng trong chuyến, vào khung giờ còn trống.
     */
    static void fillMissingMeals(List<ProposalChange> changes, int days, Presence presence, List<PlaceRef> restaurants,
                                 Function<PlaceRef, Long> cost) {
        Set<String> used = new HashSet<>();
        for (ProposalChange c : changes) {
            if (c instanceof Add a && a.place() != null && a.place().externalId() != null) {
                used.add(a.place().externalId());
            }
        }
        Iterator<PlaceRef> pool = restaurants.stream().filter(r -> r.externalId() != null && !used.contains(r.externalId()))
                .toList().iterator();
        for (int d = presence.arriveDay(); d <= presence.departDay(); d++) {
            final int day = d;
            LocalTime from = day == presence.arriveDay() && presence.arriveTime() != null ? presence.arriveTime() : LocalTime.MIN;
            LocalTime to = day == presence.departDay() && presence.departTime() != null ? presence.departTime() : LocalTime.MAX;
            for (Meal meal : Meal.values()) {
                if (from.isAfter(meal.windowStart) || to.isBefore(meal.windowEnd) || hasMeal(changes, day, meal)) {
                    continue;
                }
                Optional<LocalTime> slot = meal.slots().stream().filter(s -> isFree(changes, day, s, s.plusMinutes(meal.minutes)))
                        .findFirst();
                if (slot.isEmpty() || !pool.hasNext()) {
                    continue;
                }
                PlaceRef place = pool.next();
                Long price = cost.apply(place);
                changes.add(new Add(day, meal.label + " tại " + place.name(), ActivityType.FOOD, place, slot.get(),
                        slot.get().plusMinutes(meal.minutes), price, price == null ? null : CostSource.PRICE_LEVEL,
                        null, "Bổ sung " + meal.label.toLowerCase() + " còn thiếu"));
            }
        }
    }

    private enum Meal {
        LUNCH("Ăn trưa", LocalTime.of(11, 30), LocalTime.of(13, 30), 60,
                LocalTime.of(10, 30), LocalTime.of(14, 30), List.of(LocalTime.of(12, 0), LocalTime.of(11, 30), LocalTime.of(12, 30))),
        DINNER("Ăn tối", LocalTime.of(18, 0), LocalTime.of(20, 0), 75,
                LocalTime.of(17, 0), LocalTime.of(21, 30), List.of(LocalTime.of(18, 30), LocalTime.of(19, 0), LocalTime.of(18, 0)));

        final String label;
        final LocalTime windowStart;
        final LocalTime windowEnd;
        final int minutes;
        final LocalTime detectFrom;
        final LocalTime detectTo;
        private final List<LocalTime> slots;

        Meal(String label, LocalTime windowStart, LocalTime windowEnd, int minutes, LocalTime detectFrom,
             LocalTime detectTo, List<LocalTime> slots) {
            this.label = label;
            this.windowStart = windowStart;
            this.windowEnd = windowEnd;
            this.minutes = minutes;
            this.detectFrom = detectFrom;
            this.detectTo = detectTo;
            this.slots = slots;
        }

        List<LocalTime> slots() {
            return slots;
        }
    }

    private static boolean hasMeal(List<ProposalChange> changes, int day, Meal meal) {
        String word = meal == Meal.LUNCH ? "trưa" : "tối";
        for (ProposalChange c : changes) {
            if (!(c instanceof Add a) || a.dayNumber() != day
                    || !ItineraryGenerationService.isMainMealActivity(a.title(), a.notes(), a.activityType())) {
                continue;
            }
            if (a.startTime() == null) {
                if ((a.title() + " " + a.notes()).toLowerCase().contains(word)) {
                    return true;
                }
            } else if (!a.startTime().isBefore(meal.detectFrom) && !a.startTime().isAfter(meal.detectTo)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFree(List<ProposalChange> changes, int day, LocalTime start, LocalTime end) {
        for (ProposalChange c : changes) {
            if (c instanceof Add a && a.dayNumber() == day && a.startTime() != null
                    && a.activityType() != ActivityType.ACCOMMODATION) {
                LocalTime aEnd = a.endTime() != null && a.endTime().isAfter(a.startTime()) ? a.endTime() : a.startTime().plusMinutes(60);
                if (a.startTime().isBefore(end) && aEnd.isAfter(start)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Chặng đi: TRANSPORT đầu tiên của ngày 1; chặng về: TRANSPORT cuối cùng của ngày cuối. */
    private static int indexOf(List<ProposalChange> changes, int day, boolean first) {
        int found = -1;
        for (int i = 0; i < changes.size(); i++) {
            if (changes.get(i) instanceof Add a && a.dayNumber() == day && a.activityType() == ActivityType.TRANSPORT) {
                if (first) {
                    return i;
                }
                found = i;
            }
        }
        return found;
    }

    /**
     * Giờ bắt đầu được hoạt động sau khi xuống xe: nghỉ 1 giờ; tới nơi giữa đêm (0–6 giờ) thì cần ngủ bù,
     * không xếp gì trước 09:00 (không "săn mây 05:30" khi vừa xuống xe lúc 2 giờ sáng).
     */
    static LocalTime readyAfter(LocalTime arrive) {
        if (arrive.isBefore(LocalTime.of(6, 0))) {
            return LocalTime.of(9, 0);
        }
        LocalTime ready = arrive.plusMinutes(REST_AFTER_ARRIVAL_MINUTES);
        return ready.isBefore(arrive) ? LocalTime.MAX : ready;
    }

    /** Mô hình đã tự cảnh báo chặng dài thì không lặp lại. */
    private static boolean warned(String notes) {
        String n = notes == null ? "" : notes.toLowerCase();
        return n.contains("rất dài") || n.contains("máy bay");
    }

    private static long minutesOf(LocalTime t) {
        return t.getHour() * 60L + t.getMinute();
    }

    private static LocalTime roundUp15(long minuteOfDay) {
        long rounded = (minuteOfDay + 14) / 15 * 15;
        return rounded >= 1440 ? LocalTime.of(23, 45) : LocalTime.of((int) (rounded / 60), (int) (rounded % 60));
    }

    private static String merge(String a, String b) {
        if (b == null || b.isBlank()) {
            return a;
        }
        if (a == null || a.isBlank()) {
            return b;
        }
        return a.strip() + " " + b;
    }
}
