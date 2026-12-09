package com.tripmind.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripmind.repositories.DestinationRepository;
import com.tripmind.services.TransportLegService.Leg;
import com.tripmind.services.clients.GeocodingClient;
import com.tripmind.services.clients.GeocodingClient.GeoPoint;
import com.tripmind.services.clients.GoogleRoutesClient;
import com.tripmind.services.clients.GoogleRoutesClient.Airport;
import com.tripmind.services.clients.GoogleRoutesClient.Route;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransportLegServiceTest {

    private static final GeoPoint HANOI = new GeoPoint(new BigDecimal("21.0245"), new BigDecimal("105.8412"), null);
    private static final double DALAT_LAT = 11.9404;
    private static final double DALAT_LNG = 108.4583;

    private GoogleRoutesClient routes;
    private GeocodingClient geocoding;
    private TransportLegService service;

    @BeforeEach
    void setUp() {
        routes = mock(GoogleRoutesClient.class);
        geocoding = mock(GeocodingClient.class);
        DestinationRepository destinations = mock(DestinationRepository.class);
        when(destinations.findByNameContainingIgnoreCase(anyString())).thenReturn(List.of());
        when(geocoding.search(anyString(), any())).thenReturn(Optional.empty());
        when(geocoding.search(eq("Hà Nội"), any())).thenReturn(Optional.of(HANOI));
        service = new TransportLegService(routes, geocoding, destinations, new DistanceService(),
                mock(JdbcTemplate.class), new ObjectMapper());
    }

    @Test
    @DisplayName("C1: số giờ lấy từ Google Routes (xe khách theo tuyến công cộng, ô tô theo DRIVE) và sân bay hai đầu")
    void fromGoogleRoutes() {
        when(routes.isEnabled()).thenReturn(true);
        when(routes.drive(any(), any())).thenReturn(new GoogleRoutesClient.RouteLookup(true, new Route(1_359_129, 72_560, List.of())));
        when(routes.transit(any(), any(), eq(false))).thenReturn(new GoogleRoutesClient.RouteLookup(true, new Route(0, 119_861, List.of("BUS", "BUS"))));
        when(routes.transit(any(), any(), eq(true))).thenReturn(new GoogleRoutesClient.RouteLookup(true, null));
        when(routes.nearestAirport(any(), anyInt())).thenAnswer(inv -> {
            GoogleRoutesClient.Point p = inv.getArgument(0);
            return new GoogleRoutesClient.AirportLookup(true, p.lat() > 20
                    ? new Airport("Nội Bài", 21.2187, 105.8042, true)
                    : new Airport("Liên Khương", 11.7487, 108.3683, true));
        });

        Leg leg = service.estimate("Hà Nội", "Đà Lạt", DALAT_LAT, DALAT_LNG).orElseThrow();

        assertThat(leg.source()).isEqualTo("GOOGLE");
        assertThat(leg.roadKm()).isEqualTo(1359);
        assertThat(leg.mode("BUS").orElseThrow().minHours()).isEqualTo(33.5);
        assertThat(leg.mode("CAR").orElseThrow().minHours()).isEqualTo(20);
        assertThat(leg.mode("TRAIN")).isEmpty();
        assertThat(leg.mode("FLIGHT").orElseThrow().maxHours()).isBetween(4.0, 6.0);
        assertThat(leg.note()).contains("Nội Bài", "Liên Khương");
    }

    @Test
    @DisplayName("Tuyến công cộng có tàu thì có phương án tàu hỏa")
    void trainFromTransit() {
        when(routes.isEnabled()).thenReturn(true);
        when(routes.drive(any(), any())).thenReturn(new GoogleRoutesClient.RouteLookup(true, new Route(765_000, 40_000, List.of())));
        when(routes.transit(any(), any(), eq(false))).thenReturn(new GoogleRoutesClient.RouteLookup(true, new Route(0, 60_000, List.of("BUS"))));
        when(routes.transit(any(), any(), eq(true))).thenReturn(new GoogleRoutesClient.RouteLookup(true, new Route(0, 80_468, List.of("HEAVY_RAIL", "BUS"))));

        Leg leg = service.estimate("Hà Nội", "Đà Nẵng", 16.0544, 108.2022).orElseThrow();

        assertThat(leg.mode("TRAIN").orElseThrow().minHours()).isEqualTo(22.5);
    }

    @Test
    @DisplayName("Google tắt hoặc lỗi thì ước tính theo khoảng cách, không ghi cache")
    void fallbackWhenGoogleOff() {
        when(routes.isEnabled()).thenReturn(false);

        Leg leg = service.estimate("Hà Nội", "Đà Lạt", DALAT_LAT, DALAT_LNG).orElseThrow();

        assertThat(leg.source()).isEqualTo("ESTIMATE");
        assertThat(leg.mode("BUS").orElseThrow().minHours()).isGreaterThan(25);
        assertThat(leg.mode("FLIGHT")).isPresent();
        verify(routes, never()).drive(any(), any());
    }

    @Test
    @DisplayName("Nơi xuất phát kèm quận thì thử từng phần; 'Sài Gòn' được hiểu là TP. Hồ Chí Minh")
    void locateParts() {
        when(geocoding.search(eq("Thành phố Hồ Chí Minh"), any()))
                .thenReturn(Optional.of(new GeoPoint(new BigDecimal("10.823"), new BigDecimal("106.630"), null)));

        assertThat(service.estimate("Cầu Giấy, Hà Nội", "Đà Lạt", DALAT_LAT, DALAT_LNG)).isPresent();
        assertThat(service.estimate("Sài Gòn", "Đà Lạt", DALAT_LAT, DALAT_LNG).orElseThrow().roadKm()).isBetween(200, 400);
    }

    @Test
    @DisplayName("Không định vị được nơi xuất phát, hoặc trùng điểm đến, thì không có dữ kiện")
    void unknownOrSame() {
        assertThat(service.estimate("Làng Xyz", "Đà Lạt", DALAT_LAT, DALAT_LNG)).isEmpty();
        assertThat(service.estimate("Hà Nội", "Hà Nội", 21.03, 105.85)).isEmpty();
    }

    @Test
    @DisplayName("Nhận phương tiện từ tiêu đề hoạt động; 'thứ bảy' không bị hiểu là máy bay")
    void detectMode() {
        assertThat(TransportLegService.detectMode("Bay từ Nội Bài, chuyến bay VN123", null)).isEqualTo("FLIGHT");
        assertThat(TransportLegService.detectMode("Đi tàu hỏa SE1 tới Nha Trang", null)).isEqualTo("TRAIN");
        assertThat(TransportLegService.detectMode("Xe khách giường nằm thứ bảy", null)).isEqualTo("BUS");
        assertThat(TransportLegService.detectMode("Di chuyển tới Đà Lạt", "AUTO")).isNull();
        assertThat(TransportLegService.detectMode("Di chuyển tới Đà Lạt", "TRAIN")).isEqualTo("TRAIN");
    }

    @Test
    @DisplayName("Dữ kiện cho prompt nêu số giờ, nguồn và cảnh báo chặng dài khi chọn xe khách")
    void describeForPrompt() {
        Leg leg = new Leg("Hà Nội", "Đà Lạt", 1359, "GOOGLE", List.of(
                new TransportLegService.ModeEstimate("BUS", 33.5, 36.5),
                new TransportLegService.ModeEstimate("FLIGHT", 5, 5.5)), null);

        assertThat(TransportLegService.describe(leg, "BUS"))
                .contains("1359 km", "theo Google Maps", "xe khách: 33 giờ 30 phút – 36 giờ 30 phút", "Chặng rất dài", "máy bay");
    }

    @Test
    @DisplayName("Google trả lời không có đường bộ (ra đảo) thì chỉ có máy bay, không bịa xe khách")
    void islandOnlyFlight() {
        when(routes.isEnabled()).thenReturn(true);
        when(routes.drive(any(), any())).thenReturn(new GoogleRoutesClient.RouteLookup(true, null));
        when(routes.transit(any(), any(), anyBoolean())).thenReturn(new GoogleRoutesClient.RouteLookup(true, null));
        when(routes.nearestAirport(any(), anyInt())).thenAnswer(inv -> {
            GoogleRoutesClient.Point p = inv.getArgument(0);
            return new GoogleRoutesClient.AirportLookup(true, p.lat() > 10
                    ? new Airport("Tân Sơn Nhất", 10.8170, 106.6566, true)
                    : new Airport("Côn Đảo", 8.7318, 106.6329, false));
        });

        Leg leg = service.estimate("Hà Nội", "Côn Đảo", 8.6852, 106.6079).orElseThrow();

        assertThat(leg.mode("BUS")).isEmpty();
        assertThat(leg.roadKm()).isNull();
        assertThat(leg.mode("FLIGHT")).isPresent();
        assertThat(leg.note()).contains("không có đường bộ");
    }

    @Test
    @DisplayName("Google lỗi/hết quota thì dùng ước tính và không tra sân bay")
    void googleErrorFallsBack() {
        when(routes.isEnabled()).thenReturn(true);
        when(routes.drive(any(), any())).thenReturn(new GoogleRoutesClient.RouteLookup(false, null));
        when(routes.transit(any(), any(), anyBoolean())).thenReturn(new GoogleRoutesClient.RouteLookup(false, null));

        Leg leg = service.estimate("Hà Nội", "Đà Lạt", DALAT_LAT, DALAT_LNG).orElseThrow();

        assertThat(leg.source()).isEqualTo("ESTIMATE");
        verify(routes, never()).nearestAirport(any(), anyInt());
    }
}
