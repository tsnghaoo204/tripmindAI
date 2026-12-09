package com.tripmind.services;

import com.tripmind.domains.responses.PageResponse;
import com.tripmind.domains.responses.ToolExecutionResponse;
import com.tripmind.entities.AiToolExecutionEntity;
import com.tripmind.enums.ToolExecutionStatus;
import com.tripmind.enums.TripPhase;
import com.tripmind.repositories.AiToolExecutionRepository;
import com.tripmind.domains.requests.AdminCreateUserRequest;
import com.tripmind.domains.requests.AdminUpdateUserRequest;
import com.tripmind.entities.UserEntity;
import com.tripmind.entities.TripEntity;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.UserRepository;
import com.tripmind.repositories.TripRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Màn quản trị — Giám sát và quản trị tài khoản, kế hoạch hệ thống.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final AiToolExecutionRepository executionRepository;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public PageResponse<ToolExecutionResponse> toolExecutions(String userId, String tool, ToolExecutionStatus status,
                                                              LocalDate from, LocalDate to, int page, int size) {
        Specification<AiToolExecutionEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (tool != null && !tool.isBlank()) {
                predicates.add(cb.equal(root.get("toolName"), tool.trim()));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startOf(from)));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), startOf(to.plusDays(1))));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PageResponse.of(executionRepository.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))
                .map(e -> ToolExecutionResponse.fromEntity(e, true)));
    }

    /** Thống kê dùng AI trong khoảng ngày (mặc định 30 ngày gần nhất). */
    @Transactional(readOnly = true)
    public Map<String, Object> aiUsage(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(ZoneOffset.UTC) : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        Timestamp a = Timestamp.from(startOf(start));
        Timestamp b = Timestamp.from(startOf(end.plusDays(1)));

        Map<String, Object> turns = jdbc.queryForMap("""
                SELECT COUNT(*) AS turns,
                       COALESCE(SUM((token_usage->>'totalTokens')::bigint), 0) AS total_tokens,
                       COALESCE(SUM((token_usage->>'promptTokens')::bigint), 0) AS prompt_tokens,
                       COALESCE(SUM((token_usage->>'completionTokens')::bigint), 0) AS completion_tokens
                FROM messages WHERE role = 'ASSISTANT' AND created_at >= ? AND created_at < ?
                """, a, b);
        Map<String, Object> tools = jdbc.queryForMap("""
                SELECT COUNT(*) AS calls,
                       COUNT(*) FILTER (WHERE status <> 'OK') AS failures,
                       COALESCE(ROUND(AVG(execution_time_ms)), 0) AS avg_ms
                FROM ai_tool_executions WHERE created_at >= ? AND created_at < ?
                """, a, b);
        List<Map<String, Object>> topTools = jdbc.queryForList("""
                SELECT tool_name AS tool, COUNT(*) AS calls,
                       COUNT(*) FILTER (WHERE status <> 'OK') AS failures,
                       ROUND(AVG(execution_time_ms)) AS avg_ms
                FROM ai_tool_executions WHERE created_at >= ? AND created_at < ?
                GROUP BY tool_name ORDER BY calls DESC LIMIT 10
                """, a, b);
        List<Map<String, Object>> perDay = jdbc.queryForList("""
                SELECT CAST(created_at AT TIME ZONE 'UTC' AS date) AS day, COUNT(*) AS calls,
                       COUNT(*) FILTER (WHERE status <> 'OK') AS failures
                FROM ai_tool_executions WHERE created_at >= ? AND created_at < ?
                GROUP BY 1 ORDER BY 1
                """, a, b);

        long calls = ((Number) tools.get("calls")).longValue();
        long failures = ((Number) tools.get("failures")).longValue();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", start);
        result.put("to", end);
        result.put("assistantTurns", turns.get("turns"));
        result.put("totalTokens", turns.get("total_tokens"));
        result.put("promptTokens", turns.get("prompt_tokens"));
        result.put("completionTokens", turns.get("completion_tokens"));
        result.put("toolCalls", calls);
        result.put("toolErrorRate", calls == 0 ? 0.0 : (double) failures / calls);
        result.put("avgToolMs", tools.get("avg_ms"));
        result.put("topTools", topTools);
        result.put("perDay", perDay);

        MonthlySummary monthlySummary = computeMonthlyUsage();
        result.put("monthlyUsage", monthlySummary.months());
        result.put("peakUsageMonth", monthlySummary.peakUsageMonth());
        result.put("peakTravelMonth", monthlySummary.peakTravelMonth());
        result.put("topDestinations", computeTopDestinations());
        result.put("topPlaces", computeTopPlaces());
        return result;
    }

    private record MonthlySummary(
            List<Map<String, Object>> months,
            Map<String, Object> peakUsageMonth,
            Map<String, Object> peakTravelMonth
    ) {}

    private static String formatMonthLabel(String ym) {
        if (ym == null || ym.length() != 7) return ym;
        String[] parts = ym.split("-");
        if (parts.length != 2) return ym;
        return "Tháng " + Integer.parseInt(parts[1]) + "/" + parts[0];
    }

    private MonthlySummary computeMonthlyUsage() {
        Map<String, long[]> stats = new TreeMap<>();
        // [0]=tripsCreated, [1]=plannedDepartures, [2]=aiTurns, [3]=toolCalls, [4]=blogPosts, [5]=activeUsers, [6]=plannedTravelers
        jdbc.query("SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, COUNT(*) AS cnt FROM trips GROUP BY 1",
                rs -> {
                    String ym = rs.getString("ym");
                    if (ym != null) stats.computeIfAbsent(ym, k -> new long[7])[0] = rs.getLong("cnt");
                });
        jdbc.query("SELECT to_char(start_date, 'YYYY-MM') AS ym, COUNT(*) AS cnt, COALESCE(SUM(travelers), 0) AS travelers FROM trips GROUP BY 1",
                rs -> {
                    String ym = rs.getString("ym");
                    if (ym != null) {
                        long[] arr = stats.computeIfAbsent(ym, k -> new long[7]);
                        arr[1] = rs.getLong("cnt");
                        arr[6] = rs.getLong("travelers");
                    }
                });
        jdbc.query("SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, COUNT(*) AS cnt FROM messages WHERE role = 'ASSISTANT' GROUP BY 1",
                rs -> {
                    String ym = rs.getString("ym");
                    if (ym != null) stats.computeIfAbsent(ym, k -> new long[7])[2] = rs.getLong("cnt");
                });
        jdbc.query("SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, COUNT(*) AS cnt FROM ai_tool_executions GROUP BY 1",
                rs -> {
                    String ym = rs.getString("ym");
                    if (ym != null) stats.computeIfAbsent(ym, k -> new long[7])[3] = rs.getLong("cnt");
                });
        jdbc.query("SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, COUNT(*) AS cnt FROM blog_posts GROUP BY 1",
                rs -> {
                    String ym = rs.getString("ym");
                    if (ym != null) stats.computeIfAbsent(ym, k -> new long[7])[4] = rs.getLong("cnt");
                });
        jdbc.query("""
                SELECT ym, COUNT(DISTINCT user_id) AS active_users FROM (
                    SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, user_id FROM trips
                    UNION ALL
                    SELECT to_char(m.created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, c.user_id
                    FROM messages m JOIN conversations c ON c.id = m.conversation_id WHERE m.role = 'ASSISTANT'
                    UNION ALL
                    SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, user_id
                    FROM ai_tool_executions WHERE user_id IS NOT NULL
                    UNION ALL
                    SELECT to_char(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM') AS ym, user_id FROM blog_posts
                ) sub GROUP BY ym
                """, rs -> {
            String ym = rs.getString("ym");
            if (ym != null) stats.computeIfAbsent(ym, k -> new long[7])[5] = rs.getLong("active_users");
        });

        List<String> keys = new ArrayList<>(stats.keySet());
        if (keys.size() > 12) {
            keys = keys.subList(keys.size() - 12, keys.size());
        }

        long grandTotalUsage = 0;
        for (String ym : keys) {
            long[] a = stats.get(ym);
            grandTotalUsage += a[0] + a[2] + a[3] + a[4];
        }

        List<Map<String, Object>> monthlyRows = new ArrayList<>();
        Map<String, Object> peakUsage = null;
        long maxUsage = -1;
        Map<String, Object> peakTravel = null;
        long maxDepartures = -1;

        for (String ym : keys) {
            long[] a = stats.get(ym);
            long totalUsage = a[0] + a[2] + a[3] + a[4];
            double sharePercent = grandTotalUsage > 0 ? Math.round((totalUsage * 1000.0) / grandTotalUsage) / 10.0 : 0.0;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", ym);
            row.put("monthLabel", formatMonthLabel(ym));
            row.put("tripsCreated", a[0]);
            row.put("plannedDepartures", a[1]);
            row.put("aiTurns", a[2]);
            row.put("toolCalls", a[3]);
            row.put("blogPosts", a[4]);
            row.put("activeUsers", a[5]);
            row.put("plannedTravelers", a[6]);
            row.put("totalUsage", totalUsage);
            row.put("sharePercent", sharePercent);
            monthlyRows.add(row);

            if (totalUsage > 0 && totalUsage >= maxUsage) {
                maxUsage = totalUsage;
                peakUsage = row;
            }
            if (a[1] > 0 && a[1] >= maxDepartures) {
                maxDepartures = a[1];
                peakTravel = row;
            }
        }
        return new MonthlySummary(monthlyRows, peakUsage, peakTravel);
    }

    private static String normalizeDestKey(String raw) {
        if (raw == null) return "";
        String normalized = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        if (normalized.equals("tp ho chi minh") || normalized.equals("sai gon") || normalized.equals("ho chi minh")) {
            return "ho chi minh city";
        }
        if (normalized.equals("ha noi")) return "hanoi";
        return normalized;
    }

    private List<Map<String, Object>> computeTopDestinations() {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        Map<String, String> nameKeyToId = new HashMap<>();
        Map<String, Set<String>> uniqueUsersByDest = new HashMap<>();

        jdbc.query("SELECT id, name, country FROM destinations", rs -> {
            String id = rs.getString("id");
            String name = rs.getString("name");
            String country = rs.getString("country");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("destinationId", id);
            item.put("destinationName", name);
            item.put("country", country);
            item.put("tripCount", 0L);
            item.put("travelersCount", 0L);
            item.put("savedPlaceCount", 0L);
            item.put("blogPostCount", 0L);
            item.put("blogUpvotes", 0L);
            item.put("uniqueUsers", 0L);
            item.put("interestScore", 0L);
            byId.put(id, item);
            nameKeyToId.put(normalizeDestKey(name), id);
            uniqueUsersByDest.put(id, new HashSet<>());
        });

        jdbc.query("SELECT destination_id, user_id, COALESCE(travelers, 1) AS travelers FROM trips", rs -> {
            String destId = rs.getString("destination_id");
            Map<String, Object> item = byId.get(destId);
            if (item == null) return;
            item.put("tripCount", (Long) item.get("tripCount") + 1L);
            item.put("travelersCount", (Long) item.get("travelersCount") + rs.getLong("travelers"));
            String uid = rs.getString("user_id");
            if (uid != null) uniqueUsersByDest.get(destId).add(uid);
        });

        jdbc.query("""
                SELECT DISTINCT COALESCE(t1.destination_id, t2.destination_id) AS destination_id,
                       up.user_id,
                       up.place_id,
                       up.is_saved
                FROM user_places up
                LEFT JOIN trips t1 ON t1.id = up.trip_id
                LEFT JOIN (
                    SELECT DISTINCT a.place_id, t.destination_id
                    FROM activities a
                    JOIN itinerary_days i ON i.id = a.itinerary_day_id
                    JOIN trips t ON t.id = i.trip_id
                    WHERE a.place_id IS NOT NULL
                ) t2 ON t2.place_id = up.place_id
                WHERE COALESCE(t1.destination_id, t2.destination_id) IS NOT NULL
                """, rs -> {
            String destId = rs.getString("destination_id");
            Map<String, Object> item = byId.get(destId);
            if (item == null) return;
            if (rs.getBoolean("is_saved")) {
                item.put("savedPlaceCount", (Long) item.get("savedPlaceCount") + 1L);
            }
            String uid = rs.getString("user_id");
            if (uid != null) uniqueUsersByDest.get(destId).add(uid);
        });

        jdbc.query("SELECT destination_name, user_id, upvote_count FROM blog_posts", rs -> {
            String destId = nameKeyToId.get(normalizeDestKey(rs.getString("destination_name")));
            if (destId == null) return;
            Map<String, Object> item = byId.get(destId);
            if (item == null) return;
            item.put("blogPostCount", (Long) item.get("blogPostCount") + 1L);
            item.put("blogUpvotes", (Long) item.get("blogUpvotes") + rs.getLong("upvote_count"));
            String uid = rs.getString("user_id");
            if (uid != null) uniqueUsersByDest.get(destId).add(uid);
        });

        List<Map<String, Object>> ranked = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> entry : byId.entrySet()) {
            Map<String, Object> item = entry.getValue();
            long uniqueUsers = uniqueUsersByDest.get(entry.getKey()).size();
            long tripCount = (Long) item.get("tripCount");
            long savedCount = (Long) item.get("savedPlaceCount");
            long blogCount = (Long) item.get("blogPostCount");
            long upvotes = (Long) item.get("blogUpvotes");
            long score = uniqueUsers * 5 + tripCount * 3 + savedCount * 2 + blogCount * 2 + upvotes;
            if (score <= 0) continue;
            item.put("uniqueUsers", uniqueUsers);
            item.put("interestScore", score);
            ranked.add(item);
        }

        ranked.sort(Comparator
                .comparingLong((Map<String, Object> m) -> (Long) m.get("uniqueUsers")).reversed()
                .thenComparing(Comparator.comparingLong((Map<String, Object> m) -> (Long) m.get("interestScore")).reversed())
                .thenComparing(Comparator.comparingLong((Map<String, Object> m) -> (Long) m.get("tripCount")).reversed())
                .thenComparing(m -> String.valueOf(m.get("destinationName"))));

        return ranked.size() > 10 ? ranked.subList(0, 10) : ranked;
    }

    private List<Map<String, Object>> computeTopPlaces() {
        return jdbc.queryForList("""
                WITH place_users AS (
                    SELECT place_id, user_id FROM user_places
                    UNION
                    SELECT a.place_id, t.user_id
                    FROM activities a
                    JOIN itinerary_days d ON d.id = a.itinerary_day_id
                    JOIN trips t ON t.id = d.trip_id
                    WHERE a.place_id IS NOT NULL
                ),
                place_saved AS (
                    SELECT place_id,
                           COUNT(*) FILTER (WHERE is_saved = true) AS saved_count,
                           COUNT(*) FILTER (WHERE verdict = 'LIKE') AS like_count
                    FROM user_places
                    GROUP BY place_id
                ),
                place_sched AS (
                    SELECT place_id, COUNT(*) AS scheduled_count
                    FROM activities
                    WHERE place_id IS NOT NULL
                    GROUP BY place_id
                )
                SELECT p.id AS "placeId",
                       p.name AS "placeName",
                       p.category,
                       p.address,
                       p.rating,
                       COALESCE(ps.saved_count, 0) AS "savedCount",
                       COALESCE(ps.like_count, 0) AS "likeCount",
                       COALESCE(psc.scheduled_count, 0) AS "scheduledCount",
                       COUNT(pu.user_id) AS "uniqueUsers",
                       (COUNT(pu.user_id) * 5 + COALESCE(psc.scheduled_count, 0) * 3 + COALESCE(ps.saved_count, 0) * 2) AS "interestScore"
                FROM places p
                LEFT JOIN place_users pu ON pu.place_id = p.id
                LEFT JOIN place_saved ps ON ps.place_id = p.id
                LEFT JOIN place_sched psc ON psc.place_id = p.id
                GROUP BY p.id, p.name, p.category, p.address, p.rating, ps.saved_count, ps.like_count, psc.scheduled_count
                HAVING COUNT(pu.user_id) > 0 OR COALESCE(psc.scheduled_count, 0) > 0
                ORDER BY "uniqueUsers" DESC, "interestScore" DESC, "scheduledCount" DESC, p.rating DESC NULLS LAST, p.id ASC
                LIMIT 10
                """);
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> users(int page, int size) {
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT u.id, u.email, u.name, u.role, u.is_active AS active, u.created_at AS "createdAt",
                       (SELECT COUNT(*) FROM trips t WHERE t.user_id = u.id) AS "tripCount"
                FROM users u ORDER BY u.id DESC LIMIT ? OFFSET ?
                """, size, (long) page * size);
        return new PageResponse<>(rows, page, size, total);
    }

    /** Mức tổng hợp: tên chuyến, số ngày, số hoạt động — không có tên hoạt động, chi tiêu hay hội thoại. */
    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> trips(int page, int size) {
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM trips", Long.class);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT t.id, t.name, t.user_id AS "userId", d.name AS "destinationName", d.country, t.start_date AS "startDate",
                       t.end_date AS "endDate", t.travelers, t.currency, t.phase_override AS "phase",
                       (SELECT COUNT(*) FROM activities a JOIN itinerary_days i ON i.id = a.itinerary_day_id
                         WHERE i.trip_id = t.id) AS "activityCount",
                       (SELECT COUNT(*) FROM conversations c WHERE c.trip_id = t.id) AS "conversationCount",
                       t.created_at AS "createdAt"
                FROM trips t JOIN destinations d ON d.id = t.destination_id
                ORDER BY t.id DESC LIMIT ? OFFSET ?
                """, size, (long) page * size);
        return new PageResponse<>(rows, page, size, total);
    }

    @Transactional
    public Map<String, Object> createUser(AdminCreateUserRequest req) {
        if (userRepository.existsByEmail(req.getEmail().trim().toLowerCase())) {
            throw new AppException(ErrorCode.CONFLICT, "Email này đã được đăng ký");
        }
        UserEntity user = UserEntity.builder()
                .email(req.getEmail().trim().toLowerCase())
                .name(req.getName().trim())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole())
                .isActive(true)
                .build();
        user = userRepository.save(user);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", user.getId());
        res.put("email", user.getEmail());
        res.put("name", user.getName());
        res.put("role", user.getRole().name());
        res.put("active", user.isActive());
        res.put("createdAt", user.getCreatedAt());
        return res;
    }

    @Transactional
    public Map<String, Object> updateUser(String currentAdminId, String userId, AdminUpdateUserRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + userId));

        // Tự hạ quyền hay tự khoá thì admin mất quyền ngay; là admin duy nhất thì không ai gỡ được
        if (userId.equals(currentAdminId)) {
            if (req.getRole() != null && req.getRole() != user.getRole()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Không thể tự đổi vai trò của chính mình");
            }
            if (Boolean.FALSE.equals(req.getActive())) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Không thể tự vô hiệu hoá tài khoản của chính mình");
            }
        }

        if (req.getName() != null && !req.getName().isBlank()) {
            user.setName(req.getName().trim());
        }
        if (req.getRole() != null) {
            user.setRole(req.getRole());
        }
        if (req.getActive() != null) {
            user.setActive(req.getActive());
        }
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        }
        user = userRepository.save(user);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", user.getId());
        res.put("email", user.getEmail());
        res.put("name", user.getName());
        res.put("role", user.getRole().name());
        res.put("active", user.isActive());
        res.put("updatedAt", user.getUpdatedAt());
        return res;
    }

    @Transactional
    public void deleteUser(String currentAdminId, String targetUserId) {
        if (currentAdminId != null && currentAdminId.equals(targetUserId)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Không thể tự xoá tài khoản của chính mình");
        }
        UserEntity user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + targetUserId));
        userRepository.delete(user);
    }

    @Transactional
    public void deleteTrip(String tripId) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Trip not found: " + tripId));
        tripRepository.delete(trip);
    }

    @Transactional
    public Map<String, Object> updateTrip(String tripId, Map<String, Object> req) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Trip not found: " + tripId));
        if (req.containsKey("name") && req.get("name") != null && !req.get("name").toString().isBlank()) {
            trip.setName(req.get("name").toString().trim());
        }
        if (req.containsKey("phase")) {
            String p = (String) req.get("phase");
            trip.setPhaseOverride(p == null || p.isBlank() ? null : TripPhase.valueOf(p));
        }
        if (req.containsKey("budget") && req.get("budget") != null) {
            trip.setBudget(((Number) req.get("budget")).longValue());
        }
        trip = tripRepository.save(trip);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", trip.getId());
        res.put("name", trip.getName());
        res.put("phase", trip.getPhaseOverride() != null ? trip.getPhaseOverride().name() : null);
        return res;
    }

    private static Instant startOf(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
