package com.tripmind.services.clients;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Google Routes API (computeRoutes) cho chặng liên tỉnh và Places Nearby Search tìm sân bay gần một điểm.
 * Dùng chung khoá và cờ mock với Google Places. Lỗi/quota trả về rỗng để bên gọi dùng ước tính dự phòng.
 */
@Slf4j
@Component
public class GoogleRoutesClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String ROUTES_URL = "https://routes.googleapis.com/directions/v2:computeRoutes";
    private static final String NEARBY_URL = "https://places.googleapis.com/v1/places:searchNearby";
    private static final List<String> RAIL_TYPES = List.of("HEAVY_RAIL", "RAIL", "LONG_DISTANCE_TRAIN",
            "HIGH_SPEED_TRAIN", "INTERCITY_BUS_TRAIN", "COMMUTER_TRAIN");

    public record Point(double lat, double lng) {
    }

    /** Lộ trình: quãng đường (m), thời gian (giây), loại phương tiện công cộng đã dùng (rỗng với DRIVE). */
    public record Route(long meters, long seconds, List<String> vehicleTypes) {
        public boolean usesRail() {
            return vehicleTypes.stream().anyMatch(RAIL_TYPES::contains);
        }

        public boolean usesBus() {
            return vehicleTypes.stream().anyMatch(t -> t.contains("BUS"));
        }
    }

    public record Airport(String name, double lat, double lng, boolean international) {
    }

    /** ok=false: gọi API lỗi/hết quota; ok=true, route=null: Google trả lời là không có lộ trình (VD ra đảo). */
    public record RouteLookup(boolean ok, Route route) {
        public Optional<Route> found() {
            return Optional.ofNullable(route);
        }
    }

    /** ok=false: gọi API lỗi/hết quota (không được cache); ok=true, airport=null: quanh đó không có sân bay. */
    public record AirportLookup(boolean ok, Airport airport) {
    }

    /** Sân bay dân dụng đang khai thác có hàng nghìn lượt đánh giá; dự án/sân bay cũ chỉ vài chục. */
    private static final int MIN_AIRPORT_REVIEWS = 200;

    private final WebClient client;

    @Value("${tripmind.google.places.api-key}")
    private String apiKey;

    @Value("${tripmind.google.places.use-mock}")
    private boolean useMock;

    public GoogleRoutesClient(WebClient.Builder builder) {
        this.client = builder.clone().build();
    }

    public boolean isEnabled() {
        return !useMock && apiKey != null && !apiKey.isBlank();
    }

    /** Lái xe ô tô. */
    public RouteLookup drive(Point from, Point to) {
        return route(from, to, Map.of("travelMode", "DRIVE"));
    }

    /** Phương tiện công cộng (xe khách liên tỉnh, tàu); railOnly ưu tiên tàu hoả. */
    public RouteLookup transit(Point from, Point to, boolean railOnly) {
        Map<String, Object> body = railOnly
                ? Map.of("travelMode", "TRANSIT", "transitPreferences", Map.of("allowedTravelModes", List.of("TRAIN", "RAIL")))
                : Map.of("travelMode", "TRANSIT");
        return route(from, to, body);
    }

    private RouteLookup route(Point from, Point to, Map<String, Object> options) {
        if (!isEnabled()) {
            return new RouteLookup(false, null);
        }
        Map<String, Object> body = new java.util.HashMap<>(options);
        body.put("origin", Map.of("location", latLng(from)));
        body.put("destination", Map.of("location", latLng(to)));
        body.put("languageCode", "vi");
        try {
            JsonNode res = client.post().uri(ROUTES_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-Api-Key", apiKey)
                    .header("X-Goog-FieldMask",
                            "routes.distanceMeters,routes.duration,routes.legs.steps.transitDetails.transitLine.vehicle.type")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(TIMEOUT)
                    .block();
            JsonNode r = res == null ? null : res.path("routes").path(0);
            if (r == null || r.isMissingNode() || !r.hasNonNull("duration")) {
                return new RouteLookup(true, null);
            }
            List<String> vehicles = new ArrayList<>();
            for (JsonNode leg : r.path("legs")) {
                for (JsonNode step : leg.path("steps")) {
                    String type = step.path("transitDetails").path("transitLine").path("vehicle").path("type").asText("");
                    if (!type.isBlank()) {
                        vehicles.add(type);
                    }
                }
            }
            long seconds = Long.parseLong(r.get("duration").asText().replace("s", ""));
            return new RouteLookup(true, new Route(r.path("distanceMeters").asLong(0), seconds, vehicles));
        } catch (WebClientResponseException e) {
            log.warn("Routes API {} loi {}: {}", options.get("travelMode"), e.getStatusCode(), e.getResponseBodyAsString());
            return new RouteLookup(false, null);
        } catch (RuntimeException e) {
            log.warn("Routes API {} loi: {}", options.get("travelMode"), e.getMessage());
            return new RouteLookup(false, null);
        }
    }

    /**
     * Sân bay dân dụng chính trong bán kính (m): kết quả phổ biến nhất có tên là sân bay/cảng hàng không
     * (loại bãi trực thăng, công ty, đại lý vé, dự án chưa xây).
     */
    public AirportLookup nearestAirport(Point at, int radiusMeters) {
        if (!isEnabled()) {
            return new AirportLookup(false, null);
        }
        try {
            JsonNode res = client.post().uri(NEARBY_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-Api-Key", apiKey)
                    .header("X-Goog-FieldMask", "places.displayName,places.location,places.types,places.userRatingCount")
                    .bodyValue(Map.of(
                            // "international_airport" không lọc được trong Nearby Search (400); đọc nó từ types
                            "includedTypes", List.of("airport"),
                            // Xếp theo khoảng cách thì quanh thành phố toàn bãi trực thăng; sân bay thật đông
                            // lượt đánh giá nhất nên xếp theo độ phổ biến.
                            "maxResultCount", 5,
                            "rankPreference", "POPULARITY",
                            "languageCode", "vi",
                            "locationRestriction", Map.of("circle", Map.of(
                                    "center", Map.of("latitude", at.lat(), "longitude", at.lng()), "radius", radiusMeters))))
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(TIMEOUT)
                    .block();
            for (JsonNode p : res == null ? List.<JsonNode>of() : res.path("places")) {
                String name = p.path("displayName").path("text").asText("");
                if (!isRealAirport(name) || p.path("userRatingCount").asInt(0) < MIN_AIRPORT_REVIEWS) {
                    continue;
                }
                boolean intl = false;
                for (JsonNode t : p.path("types")) {
                    intl |= "international_airport".equals(t.asText());
                }
                return new AirportLookup(true, new Airport(name, p.path("location").path("latitude").asDouble(),
                        p.path("location").path("longitude").asDouble(), intl));
            }
            return new AirportLookup(true, null);
        } catch (WebClientResponseException e) {
            log.warn("Tim san bay loi {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return new AirportLookup(false, null);
        } catch (RuntimeException e) {
            log.warn("Tim san bay loi: {}", e.getMessage());
            return new AirportLookup(false, null);
        }
    }

    static boolean isRealAirport(String name) {
        String n = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        boolean airport = n.contains("cang hang khong") || n.contains("san bay") || n.contains("airport");
        boolean noise = n.contains("du an") || n.contains("truc thang") || n.contains("helipad") || n.contains("cong ty")
                || n.contains("doi xe") || n.contains("ve may bay") || n.contains("dai ly") || n.contains("bai do");
        return airport && !noise;
    }

    private static Map<String, Object> latLng(Point p) {
        return Map.of("latLng", Map.of("latitude", p.lat(), "longitude", p.lng()));
    }
}
