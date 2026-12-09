package com.tripmind.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripmind.domains.models.TravelPlan;
import com.tripmind.entities.DestinationEntity;
import com.tripmind.entities.TripEntity;
import com.tripmind.repositories.DestinationRepository;
import com.tripmind.services.clients.GeocodingClient;
import com.tripmind.services.clients.GoogleRoutesClient;
import com.tripmind.services.clients.GoogleRoutesClient.Airport;
import com.tripmind.services.clients.GoogleRoutesClient.Point;
import com.tripmind.services.clients.GoogleRoutesClient.Route;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Thời gian chặng liên tỉnh (đi/về) tính tự động, không để LLM đoán và không dùng bảng tuyến soạn tay:
 * <ol>
 *   <li>Định vị nơi xuất phát: bảng {@code destinations}, rồi Open-Meteo Geocoding (miễn phí).</li>
 *   <li>Google Routes API: lái xe (DRIVE), phương tiện công cộng (TRANSIT: xe khách liên tỉnh, tàu).</li>
 *   <li>Máy bay: sân bay gần hai đầu (Places Nearby Search) + giờ bay theo khoảng cách.</li>
 * </ol>
 * Kết quả lưu ở {@code transport_lookup_cache} (không seed, tự điền khi chạy). Google tắt/lỗi/hết quota thì
 * ước tính theo đường chim bay.
 */
@Slf4j
@Service
public class TransportLegService {

    /** Đường bộ Việt Nam dài hơn đường chim bay khoảng 35%. */
    static final double ROAD_FACTOR = 1.35;
    public static final double LONG_LEG_HOURS = 10;
    /** Dưới khoảng này coi như cùng nơi, không có chặng liên tỉnh. */
    static final double SAME_PLACE_KM = 20;
    static final double FLIGHT_MIN_KM = 300;
    static final int AIRPORT_RADIUS_M = 50_000;
    static final int CACHE_DAYS = 60;

    /** Khoảng giờ từ cửa tới cửa cho một phương tiện. */
    public record ModeEstimate(String mode, double minHours, double maxHours) {
        public String label() {
            return MODE_LABELS.getOrDefault(mode, mode);
        }

        public String hoursText() {
            if (minHours == maxHours) {
                return hours(minHours);
            }
            if (minHours == Math.floor(minHours) && maxHours == Math.floor(maxHours)) {
                return (int) minHours + "–" + (int) maxHours + " giờ";
            }
            return hours(minHours) + " – " + hours(maxHours);
        }
    }

    /** source: GOOGLE (Routes/Places) hoặc ESTIMATE (ước tính theo khoảng cách). */
    public record Leg(String from, String to, Integer roadKm, String source, List<ModeEstimate> modes, String note) {
        public Optional<ModeEstimate> mode(String mode) {
            String m = normalizeMode(mode);
            return modes.stream().filter(e -> e.mode().equals(m)).findFirst();
        }

        public String sourceLabel() {
            return "GOOGLE".equals(source) ? "theo Google Maps" : "ước tính theo khoảng cách";
        }
    }

    static final Map<String, String> MODE_LABELS = Map.of(
            "BUS", "xe khách", "TRAIN", "tàu hỏa", "FLIGHT", "máy bay", "CAR", "ô tô tự lái", "MOTORBIKE", "xe máy");

    /** Tên gọi khác mà geocoder không hiểu đúng ("Sài Gòn" ra một ấp ở Cần Thơ). */
    private static final Map<String, String> CANONICAL = Map.of(
            "sai gon", "Thành phố Hồ Chí Minh", "saigon", "Thành phố Hồ Chí Minh", "hcm", "Thành phố Hồ Chí Minh",
            "tp hcm", "Thành phố Hồ Chí Minh", "tphcm", "Thành phố Hồ Chí Minh", "ho chi minh", "Thành phố Hồ Chí Minh",
            "hn", "Hà Nội", "hanoi", "Hà Nội");

    private final GoogleRoutesClient routes;
    private final GeocodingClient geocoding;
    private final DestinationRepository destinationRepository;
    private final DistanceService distanceService;
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public TransportLegService(GoogleRoutesClient routes, GeocodingClient geocoding,
                               DestinationRepository destinationRepository, DistanceService distanceService,
                               JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.routes = routes;
        this.geocoding = geocoding;
        this.destinationRepository = destinationRepository;
        this.distanceService = distanceService;
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    /** Chặng từ nơi xuất phát của chuyến tới điểm đến; rỗng khi chưa có nơi xuất phát hoặc không định vị được. */
    public Optional<Leg> forTrip(TripEntity trip) {
        TravelPlan plan = trip.getTravelPlan();
        DestinationEntity dest = trip.getDestination();
        if (plan == null || !plan.hasOrigin() || dest == null) {
            return Optional.empty();
        }
        return estimate(plan.origin(), dest.getName(),
                dest.getLatitude() == null ? null : dest.getLatitude().doubleValue(),
                dest.getLongitude() == null ? null : dest.getLongitude().doubleValue());
    }

    /** toLat/toLng: tọa độ điểm đến nếu đã biết (điểm đến của chuyến); null thì định vị theo tên. */
    public Optional<Leg> estimate(String origin, String destination, Double toLat, Double toLng) {
        Optional<Point> from = locate(origin);
        Optional<Point> to = toLat != null && toLng != null ? Optional.of(new Point(toLat, toLng)) : locate(destination);
        if (from.isEmpty() || to.isEmpty()) {
            return Optional.empty();
        }
        double straightKm = km(from.get(), to.get());
        if (straightKm < SAME_PLACE_KM) {
            return Optional.empty();
        }
        String fromName = origin.strip();
        String toName = destination == null ? "" : destination.strip();
        String key = String.format(Locale.ROOT, "%.2f,%.2f>%.2f,%.2f", from.get().lat(), from.get().lng(),
                to.get().lat(), to.get().lng());
        Optional<Leg> cached = readCache("LEG", key, Leg.class);
        if (cached.isPresent()) {
            Leg c = cached.get();
            return Optional.of(new Leg(fromName, toName, c.roadKm(), c.source(), c.modes(), c.note()));
        }
        Optional<Leg> computed = fromGoogle(fromName, toName, from.get(), to.get(), straightKm);
        computed.ifPresent(leg -> writeCache("LEG", key, leg));
        return Optional.of(computed.orElseGet(() -> estimateFromDistance(fromName, toName, straightKm)));
    }

    Optional<Leg> fromGoogle(String fromName, String toName, Point a, Point b, double straightKm) {
        if (!routes.isEnabled()) {
            return Optional.empty();
        }
        GoogleRoutesClient.RouteLookup driveLookup = routes.drive(a, b);
        GoogleRoutesClient.RouteLookup transitLookup = routes.transit(a, b, false);
        if (driveLookup == null || transitLookup == null || (!driveLookup.ok() && !transitLookup.ok())) {
            return Optional.empty(); // Google lỗi/hết quota: dùng ước tính, không cache
        }
        Optional<Route> drive = driveLookup.found();
        Optional<Route> transit = transitLookup.found();
        Optional<Route> rail = Optional.empty();
        if (straightKm > 80) {
            GoogleRoutesClient.RouteLookup railLookup = routes.transit(a, b, true);
            rail = railLookup == null ? Optional.empty() : railLookup.found();
        }
        List<ModeEstimate> modes = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        if (drive.isEmpty() && transit.isEmpty()) {
            // Google trả lời không có lộ trình đường bộ (ra đảo): chỉ còn máy bay hoặc tàu biển
            notes.add("không có đường bộ, phải đi máy bay hoặc tàu/phà ra đảo");
        }
        double driveH = drive.map(r -> r.seconds() / 3600.0).orElse(0.0);

        if (transit.isPresent() && transit.get().usesBus() && !transit.get().usesRail()) {
            double h = transit.get().seconds() / 3600.0;
            modes.add(range("BUS", h, h * 1.1));
            notes.add("xe khách theo tuyến xe công cộng trên Google Maps");
        } else if (drive.isPresent()) {
            // Không có tuyến xe khách: xe khách chậm hơn ô tô ~30%, cộng nghỉ 30 phút mỗi 4 giờ
            double h = driveH * 1.3 + 0.5 * Math.floor(driveH / 4);
            modes.add(range("BUS", h, h * 1.15));
        }
        Optional<Route> train = rail.filter(Route::usesRail).or(() -> transit.filter(Route::usesRail));
        train.ifPresent(r -> modes.add(range("TRAIN", r.seconds() / 3600.0, r.seconds() / 3600.0 * 1.1)));
        if (drive.isPresent()) {
            double h = driveH + 0.25 * Math.floor(driveH / 2);
            modes.add(range("CAR", driveH, h * 1.1));
            notes.add(String.format(Locale.ROOT, "lái xe %d km, %s", drive.get().meters() / 1000, hours(roundHalf(driveH))));
        }
        if (straightKm >= FLIGHT_MIN_KM || (drive.isEmpty() && transit.isEmpty())) {
            Optional<Airport> apA = airport(a);
            Optional<Airport> apB = airport(b);
            if (apA.isPresent() && apB.isPresent()) {
                Point pa = new Point(apA.get().lat(), apA.get().lng());
                Point pb = new Point(apB.get().lat(), apB.get().lng());
                double airKm = km(pa, pb);
                if (airKm >= 100) {
                    // 1,5 giờ thủ tục + giờ bay (~750 km/h, thêm 30 phút cất/hạ cánh) + 30 phút nhận hành lý
                    // + đường ra/vào sân bay (~35 km/h)
                    double access = (km(a, pa) + km(pb, b)) * ROAD_FACTOR / 35.0;
                    double door = 1.5 + airKm / 750.0 + 0.5 + 0.5 + access;
                    modes.add(range("FLIGHT", door, door + 0.5));
                    notes.add("bay " + apA.get().name() + " → " + apB.get().name());
                }
            }
        }
        // Không có đường bộ (ra đảo) thì không ghi km đường bộ
        Integer roadKm = drive.map(r -> (int) (r.meters() / 1000))
                .orElse(transit.isPresent() ? (int) Math.round(straightKm * ROAD_FACTOR) : null);
        return Optional.of(new Leg(fromName, toName, roadKm, "GOOGLE", modes,
                "Số liệu Google Maps: " + String.join("; ", notes) + "."));
    }

    private Optional<Airport> airport(Point p) {
        String key = String.format(Locale.ROOT, "%.1f,%.1f", p.lat(), p.lng());
        Optional<Airport> cached = readCache("AIRPORT", key, Airport.class);
        if (cached.isPresent()) {
            return cached.filter(a -> a.name() != null && !a.name().isBlank());
        }
        GoogleRoutesClient.AirportLookup lookup = routes.nearestAirport(p, AIRPORT_RADIUS_M);
        if (lookup == null || !lookup.ok()) {
            return Optional.empty();
        }
        // Lưu cả kết quả "không có sân bay" để không tra lại; lỗi/hết quota thì không lưu
        writeCache("AIRPORT", key, lookup.airport() != null ? lookup.airport() : new Airport("", 0, 0, false));
        return Optional.ofNullable(lookup.airport());
    }

    /** Toạ độ một địa danh: bảng điểm đến, rồi geocoder (thử cả cụm, rồi từng phần "Cầu Giấy, Hà Nội"). */
    Optional<Point> locate(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        String folded = normalizeName(text);
        Optional<Point> cached = readCache("GEOCODE", folded, Point.class);
        if (cached.isPresent()) {
            return cached;
        }
        List<String> candidates = new ArrayList<>();
        candidates.add(text.strip());
        for (String part : text.split("[,;/]")) {
            if (!part.isBlank() && !candidates.contains(part.strip())) {
                candidates.add(part.strip());
            }
        }
        Optional<Point> found = Optional.empty();
        for (String c : candidates) {
            String canonical = CANONICAL.getOrDefault(normalizeName(c), c);
            found = fromDestinations(canonical);
            if (found.isEmpty()) {
                found = geocoding.search(canonical, "Việt Nam")
                        .map(g -> new Point(g.latitude().doubleValue(), g.longitude().doubleValue()));
            }
            if (found.isPresent()) {
                break;
            }
        }
        found.ifPresent(p -> writeCache("GEOCODE", folded, p));
        return found;
    }

    private Optional<Point> fromDestinations(String name) {
        String n = normalizeName(name);
        return destinationRepository.findByNameContainingIgnoreCase(name.strip()).stream()
                .filter(d -> d.getLatitude() != null && d.getLongitude() != null && normalizeName(d.getName()).equals(n))
                .findFirst()
                .map(d -> new Point(d.getLatitude().doubleValue(), d.getLongitude().doubleValue()));
    }

    private <T> Optional<T> readCache(String kind, String key, Class<T> type) {
        try {
            List<String> rows = jdbc.queryForList(
                    "SELECT payload::text FROM transport_lookup_cache WHERE kind = ? AND cache_key = ?"
                            + " AND created_at > now() - make_interval(days => ?)", String.class, kind, key, CACHE_DAYS);
            return rows == null || rows.isEmpty() ? Optional.empty() : Optional.of(objectMapper.readValue(rows.get(0), type));
        } catch (Exception e) {
            log.debug("Doc cache {} {} loi: {}", kind, key, e.getMessage());
            return Optional.empty();
        }
    }

    private void writeCache(String kind, String key, Object payload) {
        try {
            jdbc.update("INSERT INTO transport_lookup_cache (kind, cache_key, payload, created_at) VALUES (?, ?, ?::jsonb, now())"
                            + " ON CONFLICT (kind, cache_key) DO UPDATE SET payload = EXCLUDED.payload, created_at = now()",
                    kind, key, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("Ghi cache {} {} loi: {}", kind, key, e.getMessage());
        }
    }

    private double km(Point a, Point b) {
        return distanceService.calculateDistanceMeters(a.lat(), a.lng(), b.lat(), b.lng()) / 1000.0;
    }

    private static ModeEstimate range(String mode, double min, double max) {
        double lo = Math.max(0.5, roundHalf(min));
        return new ModeEstimate(mode, lo, Math.max(lo, roundHalf(max)));
    }

    /** Dự phòng khi không gọi được Google: xe khách ~45 km/h kể cả nghỉ, ô tô ~55 km/h, máy bay khi xa. */
    static Leg estimateFromDistance(String from, String to, double straightKm) {
        int roadKm = (int) (Math.round(straightKm * ROAD_FACTOR / 10.0) * 10);
        List<ModeEstimate> modes = new ArrayList<>();
        double bus = roundHalf(roadKm / 45.0);
        double car = roundHalf(roadKm / 55.0);
        modes.add(new ModeEstimate("BUS", Math.max(0.5, bus), Math.max(1, roundHalf(bus * 1.15))));
        modes.add(new ModeEstimate("CAR", Math.max(0.5, car), Math.max(1, roundHalf(car * 1.15))));
        if (straightKm >= 400) {
            double door = roundHalf(straightKm / 750.0 + 0.5 + 3);
            modes.add(new ModeEstimate("FLIGHT", door, door + 0.5));
        }
        return new Leg(from, to, roadKm, "ESTIMATE", modes,
                "Ước tính theo khoảng cách (~" + roadKm + " km đường bộ), chưa tra được Google Maps.");
    }

    static String normalizeName(String text) {
        return DestinationKnowledgeService.fold(text).replaceAll("[^a-z0-9]+", " ").replaceAll("\\s+", " ").strip()
                .replaceFirst("^(tp|thanh pho|tinh) (?=\\p{L})", "");
    }

    static String normalizeMode(String mode) {
        return mode == null ? null : mode.strip().toUpperCase(Locale.ROOT);
    }

    /** Đoán phương tiện từ tiêu đề/ghi chú hoạt động TRANSPORT mà mô hình viết. */
    public static String detectMode(String text, String fallback) {
        String t = " " + DestinationKnowledgeService.fold(text) + " ";
        if (t.contains("may bay") || t.contains("chuyen bay") || t.contains("san bay") || t.startsWith(" bay ")
                || t.matches(".* bay (tu|den|toi|ra|vao|ve|thang) .*")) {
            return "FLIGHT";
        }
        if (t.contains("tau hoa") || t.contains("tau thong nhat") || t.contains("tau giuong") || t.contains("ga tau")
                || t.contains(" tau se") || t.contains("tau dem")) {
            return "TRAIN";
        }
        if (t.contains("xe khach") || t.contains("limousine") || t.contains("giuong nam") || t.contains("xe bus")
                || t.contains("xe buyt") || t.contains("nha xe")) {
            return "BUS";
        }
        if (t.contains("xe may")) {
            return "MOTORBIKE";
        }
        if (t.contains("o to") || t.contains("tu lai") || t.contains("xe rieng") || t.contains("xe hoi")) {
            return "CAR";
        }
        String f = normalizeMode(fallback);
        return f == null || f.equals("AUTO") ? null : f;
    }

    /** Ước tính cho phương tiện; xe máy suy từ ô tô × 1,3. */
    public static Optional<ModeEstimate> estimateFor(Leg leg, String mode) {
        String m = normalizeMode(mode);
        if (m == null) {
            return Optional.empty();
        }
        if (m.equals("MOTORBIKE")) {
            return leg.mode("CAR").map(c -> new ModeEstimate("MOTORBIKE", roundHalf(c.minHours() * 1.3), roundHalf(c.maxHours() * 1.3)));
        }
        return leg.mode(m);
    }

    /** Khối dữ kiện chèn vào prompt sinh lịch trình. */
    public static String describe(Leg leg, String plannedMode) {
        StringBuilder sb = new StringBuilder();
        sb.append("Chặng ").append(leg.from()).append(" → ").append(leg.to());
        if (leg.roadKm() != null) {
            sb.append(", khoảng ").append(leg.roadKm()).append(" km đường bộ");
        }
        sb.append(" (").append(leg.sourceLabel()).append("):\n");
        for (ModeEstimate m : leg.modes()) {
            sb.append("- ").append(m.label()).append(": ").append(m.hoursText()).append(" từ cửa tới cửa\n");
        }
        if (leg.note() != null) {
            sb.append("- Ghi chú: ").append(leg.note()).append('\n');
        }
        String planned = normalizeMode(plannedMode);
        Optional<ModeEstimate> chosen = planned == null || planned.equals("AUTO") ? Optional.empty() : estimateFor(leg, planned);
        if (chosen.isPresent()) {
            sb.append("Người dùng chọn ").append(chosen.get().label()).append(": dùng đúng ").append(chosen.get().hoursText())
                    .append(" cho cả chặng đi và chặng về.");
            if (chosen.get().maxHours() > LONG_LEG_HOURS) {
                leg.mode("FLIGHT").ifPresent(f ->
                        sb.append(" Chặng rất dài: ghi cảnh báo trong `notes` và nhắc phương án máy bay (").append(f.hoursText()).append(")."));
            }
        } else if (planned != null && !planned.equals("AUTO")) {
            sb.append("Phương tiện người dùng chọn (").append(MODE_LABELS.getOrDefault(planned, planned))
                    .append(") không có trên tuyến này; chọn phương tiện khả thi nhất trong danh sách và ghi lý do trong `notes`.");
        } else {
            sb.append("Người dùng chưa chọn phương tiện: chặng đường bộ trên ").append((int) LONG_LEG_HOURS)
                    .append(" giờ mà có máy bay thì ưu tiên máy bay.");
        }
        return sb.toString();
    }

    /** Dạng dữ liệu cho tool của trợ lý. */
    public static Map<String, Object> toMap(Leg leg) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("from", leg.from());
        out.put("to", leg.to());
        out.put("roadKm", leg.roadKm());
        out.put("source", leg.sourceLabel());
        List<Map<String, Object>> modes = new ArrayList<>();
        for (ModeEstimate m : leg.modes()) {
            modes.add(Map.of("mode", m.label(), "hoursDoorToDoor", m.hoursText()));
        }
        out.put("modes", modes);
        if (leg.note() != null) {
            out.put("note", leg.note());
        }
        return out;
    }

    static double roundHalf(double hours) {
        return Math.round(hours * 2) / 2.0;
    }

    static String hours(double h) {
        int whole = (int) h;
        int minutes = (int) Math.round((h - whole) * 60);
        if (whole == 0) {
            return minutes + " phút";
        }
        return minutes == 0 ? whole + " giờ" : whole + " giờ " + minutes + " phút";
    }
}
