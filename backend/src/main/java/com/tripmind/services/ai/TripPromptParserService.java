package com.tripmind.services.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripmind.entities.DestinationEntity;
import com.tripmind.repositories.DestinationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import com.tripmind.configurations.properties.TripProperties;

import java.text.Normalizer;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TripPromptParserService {

    private static final Duration LLM_BUDGET = Duration.ofSeconds(30);
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MAX_TRAVELERS = 50;
    private static final long MAX_BUDGET = 100_000_000_000L;

    private final LlmGateway llm;
    private final DestinationRepository destinationRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TripProperties tripProperties;

    public Map<String, Object> parsePrompt(String userPrompt) {
        if (userPrompt == null || userPrompt.isBlank()) {
            return Collections.emptyMap();
        }

        Map<String, Object> result = new LinkedHashMap<>();

        // 1. Phân tích ngữ nghĩa động bằng Gemini nếu đã cấu hình
        if (llm.isConfigured()) {
            try {
                String systemPrompt = """
                    Bạn là trợ lý AI chuyên phân tích yêu cầu lập kế hoạch du lịch bằng tiếng Việt hoặc tiếng Anh.
                    Hãy đọc kỹ câu mô tả của người dùng và trích xuất thành một JSON có các trường sau:
                    - destination: tên địa điểm/thành phố/quốc gia người dùng muốn đến (VD: "Nha Trang", "Đà Lạt", "Tokyo", "Côn Đảo", "Paris"...)
                    - country: quốc gia tương ứng (VD: "Việt Nam", "Nhật Bản", "Pháp"...)
                    - latitude: toạ độ vĩ độ xấp xỉ của địa danh (số thực, VD: 12.2388)
                    - longitude: toạ độ kinh độ xấp xỉ của địa danh (số thực, VD: 109.1967)
                    - timezone: múi giờ chuẩn IANA (chuỗi, VD: "Asia/Ho_Chi_Minh", "Asia/Tokyo", "Europe/Paris"...)
                    - days: số ngày đi (số nguyên, VD: "2 ngày 1 đêm" -> 2; nếu không nhắc thì mặc định 3)
                    - nights: số đêm (số nguyên, VD: "2 ngày 1 đêm" -> 1; nếu không nhắc thì mặc định 2)
                    - travelers: số lượng người đi (số nguyên, VD: "cho 2 người", "cùng người yêu" -> 2; mặc định 2)
                    - budget: dự toán ngân sách bằng VND (số nguyên, VD: "4 triệu" -> 4000000, "5tr" -> 5000000; nếu không có thì null)
                    - travelStyle: "RELAXED" (nếu có từ chill, thư thả, nghỉ dưỡng), "FAST_PACED" (nếu có từ trải nghiệm, khám phá nhiều), hoặc "BALANCED" (mặc định)
                    - childrenCount: số trẻ em (dưới 12 tuổi, mặc định 0)
                    - seniorsCount: số người cao tuổi (> 60 tuổi, mặc định 0)
                    - hasVegetarian: boolean (true nếu có ăn chay)
                    - hasMobilityDifficulty: boolean (true nếu khó đi lại, hạn chế đi bộ xa)
                    - origin: nơi xuất phát/quê của người dùng (VD: "tôi là người Hà Tĩnh", "từ Hà Nội" -> "Hà Tĩnh", "Hà Nội"; không nhắc thì null)
                    - transportMode: "BUS" | "TRAIN" | "FLIGHT" | "CAR" | "MOTORBIKE" nếu người dùng nhắc, không thì null
                    - localTransport: "TAXI" | "MOTORBIKE_RENTAL" | "OWN_VEHICLE" | "WALK" nếu nhắc, không thì null
                    - lodgingType: "HOMESTAY" | "HOTEL" | "RESORT" nếu nhắc, không thì null
                    - interests: mảng sở thích ngắn, ưu tiên các nhãn ["thiên nhiên", "check-in", "ẩm thực", "cà phê", "săn mây", "biển", "văn hóa tâm linh", "mạo hiểm", "nghỉ dưỡng", "mua sắm"]; sở thích người dùng nêu mà không có nhãn tương ứng thì giữ nguyên cụm từ ngắn của họ (VD "chợ đêm"); KHÔNG thêm sở thích người dùng không nhắc
                    - startDate: ngày khởi hành dạng YYYY-MM-DD nếu người dùng nêu ("20/12", "thứ 7 tuần này", "đầu tháng sau"...), không nêu thì null. Hôm nay là {today}; ngày đã qua trong năm nay thì hiểu là năm sau
                    - childAges: mảng tuổi trẻ em nếu có nhắc (VD: "bé 5 tuổi" -> [5]), không thì []
                    - motionSickness: boolean (true nếu có người say xe)
                    - avoid: điều người dùng không muốn (chuỗi ngắn), không có thì null

                    Chỉ trả về DUY NHẤT một chuỗi JSON hợp lệ, không bọc markdown ```json và không có văn bản giải thích.
                    """;

                Prompt prompt = new Prompt(
                        List.of(new SystemMessage(systemPrompt.replace("{today}", today(null).toString())),
                                new UserMessage(userPrompt)),
                        OpenAiChatOptions.builder().temperature(0.1).build()
                );

                String text = LlmGateway.text(llm.call(prompt, Instant.now(clock).plus(LLM_BUDGET)));
                if (text != null && text.contains("{") && text.contains("}")) {
                    int start = text.indexOf('{');
                    int end = text.lastIndexOf('}');
                    JsonNode node = objectMapper.readTree(text.substring(start, end + 1));

                    // text(): bỏ giá trị null/"null" mô hình trả về, tránh tiêu đề "Kế hoạch du lịch null"
                    String destination = Optional.ofNullable(text(node, "destination")).orElse("");
                    String country = Optional.ofNullable(text(node, "country")).orElse("Việt Nam");
                    Double lat = node.has("latitude") && !node.get("latitude").isNull() ? node.get("latitude").asDouble() : null;
                    Double lng = node.has("longitude") && !node.get("longitude").isNull() ? node.get("longitude").asDouble() : null;
                    String timezone = Optional.ofNullable(text(node, "timezone")).orElse("Asia/Ho_Chi_Minh");

                    int days = clampDays(node.has("days") && node.get("days").asInt() > 0 ? node.get("days").asInt() : 3);
                    int nights = node.has("nights") && node.get("nights").asInt() >= 0
                            ? Math.min(node.get("nights").asInt(), days) : Math.max(1, days - 1);
                    int travelers = Math.min(MAX_TRAVELERS,
                            node.has("travelers") && node.get("travelers").asInt() > 0 ? node.get("travelers").asInt() : 2);
                    Long budget = node.has("budget") && !node.get("budget").isNull() && node.get("budget").asLong() > 0
                            ? Math.min(node.get("budget").asLong(), MAX_BUDGET) : null;
                    String travelStyle = node.has("travelStyle") ? node.get("travelStyle").asText() : "BALANCED";
                    int childrenCount = node.has("childrenCount") ? node.get("childrenCount").asInt() : 0;
                    int seniorsCount = node.has("seniorsCount") ? node.get("seniorsCount").asInt() : 0;
                    boolean hasVegetarian = node.has("hasVegetarian") && node.get("hasVegetarian").asBoolean();
                    boolean hasMobilityDifficulty = node.has("hasMobilityDifficulty") && node.get("hasMobilityDifficulty").asBoolean();

                    LocalDate tomorrow = startDate(userPrompt, text(node, "startDate"), today(timezone));
                    LocalDate returnDate = tomorrow.plusDays(days - 1);

                    result.put("title", destination.isBlank()
                            ? "Chuyến đi " + days + " ngày " + nights + " đêm"
                            : "Kế hoạch du lịch " + destination + " " + days + " ngày " + nights + " đêm");
                    result.put("destinationName", destination);
                    result.put("country", country);
                    result.put("latitude", lat);
                    result.put("longitude", lng);
                    result.put("timezone", timezone);
                    result.put("startDate", tomorrow.toString());
                    result.put("endDate", returnDate.toString());
                    result.put("days", days);
                    result.put("nights", nights);
                    result.put("travelers", travelers);
                    result.put("budget", budget != null ? budget : (long) days * travelers * 800000L);
                    result.put("travelStyle", travelStyle);
                    result.put("childrenCount", childrenCount);
                    result.put("seniorsCount", seniorsCount);
                    result.put("hasVegetarian", hasVegetarian);
                    result.put("hasMobilityDifficulty", hasMobilityDifficulty);
                    result.put("origin", text(node, "origin"));
                    result.put("transportMode", text(node, "transportMode"));
                    result.put("localTransport", text(node, "localTransport"));
                    result.put("lodgingType", text(node, "lodgingType"));
                    result.put("interests", node.has("interests") && node.get("interests").isArray()
                            ? mergeInterests(objectMapper.convertValue(node.get("interests"), List.class), userPrompt)
                            : mergeInterests(List.of(), userPrompt));
                    result.put("childAges", node.has("childAges") && node.get("childAges").isArray()
                            ? objectMapper.convertValue(node.get("childAges"), List.class) : List.of());
                    result.put("motionSickness", node.has("motionSickness") && node.get("motionSickness").asBoolean());
                    result.put("avoid", text(node, "avoid"));

                    // Tra cứu động trong CSDL (không gán cứng)
                    if (!destination.isBlank()) {
                        Optional<DestinationEntity> match = matchDestination(destination);
                        result.put("destinationId", match.map(DestinationEntity::getId).orElse(null));
                        result.put("isCustomDestination", match.isEmpty());
                    }

                    return result;
                }
            } catch (Exception e) {
                log.warn("Gemini parse prompt that bai, dung bo phan tich dong: {}", e.getMessage());
            }
        }

        // 2. Dự phòng động không fix cứng bất kỳ thành phố nào
        return dynamicFallbackParse(userPrompt);
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() || v.asText().isBlank() || "null".equals(v.asText()) ? null : v.asText().trim();
    }

    private Map<String, Object> dynamicFallbackParse(String prompt) {
        Map<String, Object> res = new LinkedHashMap<>();
        String p = prompt.trim();

        // Bóc tách tên địa điểm theo cấu trúc câu tiếng Việt ("đi <tên>", "đến <tên>", "du lịch <tên>")
        String dest = "";
        java.util.regex.Matcher mDest = java.util.regex.Pattern
                .compile("(?:đi|đến|tới|du lịch)\\s+([a-zA-ZÀ-ỹ\\s]+?)(?:\\s+\\d+\\s*(?:ngày|n|đêm)|\\s+trong|\\s+cho|\\s+cùng|\\s+ngân|\\s*$)",
                        java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(p);
        if (mDest.find()) {
            dest = mDest.group(1).trim();
        }
        if (dest.isBlank()) {
            dest = "Điểm đến tùy chọn";
        }

        int days = 3;
        int nights = 2;
        java.util.regex.Matcher mDays = java.util.regex.Pattern
                .compile("(\\d+)\\s*ngày\\s*(\\d+)\\s*đêm|(\\d+)\\s*n\\s*(\\d+)\\s*đ", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(p);
        if (mDays.find()) {
            String d = mDays.group(1) != null ? mDays.group(1) : mDays.group(3);
            String n = mDays.group(2) != null ? mDays.group(2) : mDays.group(4);
            days = clampDays(safeInt(d, 3));
            nights = Math.min(safeInt(n, days - 1), days);
        } else {
            java.util.regex.Matcher mDaysOnly = java.util.regex.Pattern
                    .compile("(\\d+)\\s*ngày", java.util.regex.Pattern.CASE_INSENSITIVE)
                    .matcher(p);
            if (mDaysOnly.find()) {
                days = clampDays(safeInt(mDaysOnly.group(1), 3));
                nights = Math.max(1, days - 1);
            }
        }

        int travelers = 2;
        java.util.regex.Matcher mTravelers = java.util.regex.Pattern
                .compile("(?:cho|cùng|\\+)?\\s*(\\d+)\\s*(?:người|bạn|khách)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(p);
        if (mTravelers.find()) {
            travelers = Math.clamp(safeInt(mTravelers.group(1), 2), 1, MAX_TRAVELERS);
        } else if (p.toLowerCase().contains("người yêu") || p.toLowerCase().contains("cặp đôi") || p.toLowerCase().contains("vợ")) {
            travelers = 2;
        } else if (p.toLowerCase().contains("một mình") || p.toLowerCase().contains("solo") || p.toLowerCase().contains("1 người")) {
            travelers = 1;
        } else if (p.toLowerCase().contains("gia đình")) {
            travelers = 4;
        }

        long budget = 5000000L;
        java.util.regex.Matcher mTrieu = java.util.regex.Pattern
                .compile("(\\d+(?:[.,]\\d+)?)\\s*(?:triệu|tr|củ)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(p);
        if (mTrieu.find()) {
            budget = (long) Math.min(Double.parseDouble(mTrieu.group(1).replace(",", ".")) * 1000000, MAX_BUDGET);
        } else {
            budget = Math.max(3000000L, (long) days * travelers * 800000L);
        }

        LocalDate tomorrow = startDate(p, null, today(null));
        LocalDate returnDate = tomorrow.plusDays(days - 1);

        res.put("title", "Kế hoạch du lịch " + dest + " " + days + " ngày " + nights + " đêm");
        res.put("destinationName", dest);
        res.put("country", "Việt Nam");
        res.put("startDate", tomorrow.toString());
        res.put("endDate", returnDate.toString());
        res.put("days", days);
        res.put("nights", nights);
        res.put("travelers", travelers);
        res.put("budget", budget);
        res.put("travelStyle", p.toLowerCase().contains("chill") || p.toLowerCase().contains("thư thả") ? "RELAXED" : "BALANCED");
        res.put("childrenCount", p.toLowerCase().contains("bé") || p.toLowerCase().contains("trẻ") ? 1 : 0);
        res.put("seniorsCount", p.toLowerCase().contains("già") || p.toLowerCase().contains("ông bà") ? 1 : 0);
        res.put("hasVegetarian", p.toLowerCase().contains("chay"));
        res.put("hasMobilityDifficulty", p.toLowerCase().contains("đi lại"));
        res.put("interests", mergeInterests(List.of(), p));

        Optional<DestinationEntity> match = matchDestination(dest);
        res.put("destinationId", match.map(DestinationEntity::getId).orElse(null));
        res.put("isCustomDestination", match.isEmpty());

        return res;
    }

    /** Nhãn sở thích nhận ra trực tiếp từ câu người dùng gõ: từ khoá (đã bỏ dấu) → nhãn. */
    private static final Map<String, String> INTEREST_KEYWORDS = new LinkedHashMap<>();

    static {
        INTEREST_KEYWORDS.put("ca phe", "cà phê");
        INTEREST_KEYWORDS.put("cafe", "cà phê");
        INTEREST_KEYWORDS.put("san may", "săn mây");
        INTEREST_KEYWORDS.put("bien", "biển");
        INTEREST_KEYWORDS.put("am thuc", "ẩm thực");
        INTEREST_KEYWORDS.put("an uong", "ẩm thực");
        INTEREST_KEYWORDS.put("thien nhien", "thiên nhiên");
        INTEREST_KEYWORDS.put("check in", "check-in");
        INTEREST_KEYWORDS.put("song ao", "check-in");
        INTEREST_KEYWORDS.put("tam linh", "văn hóa tâm linh");
        INTEREST_KEYWORDS.put("di chua", "văn hóa tâm linh");
        INTEREST_KEYWORDS.put("mao hiem", "mạo hiểm");
        INTEREST_KEYWORDS.put("trekking", "mạo hiểm");
        INTEREST_KEYWORDS.put("nghi duong", "nghỉ dưỡng");
        INTEREST_KEYWORDS.put("mua sam", "mua sắm");
    }

    /**
     * Gộp sở thích mô hình trả về với nhãn nhận ra trực tiếp từ câu gõ; nhãn từ câu gõ đứng trước
     * để sở thích người dùng nêu rõ không bị mô hình thay bằng nhãn chung chung.
     */
    static List<String> mergeInterests(List<?> fromModel, String prompt) {
        String folded = " " + fold(prompt) + " ";
        java.util.LinkedHashSet<String> merged = new java.util.LinkedHashSet<>();
        INTEREST_KEYWORDS.forEach((keyword, label) -> {
            if (folded.contains(" " + keyword + " ")) {
                merged.add(label);
            }
        });
        if (fromModel != null) {
            fromModel.stream().filter(java.util.Objects::nonNull).map(Object::toString).map(String::strip)
                    .filter(v -> !v.isEmpty() && v.length() <= 40).forEach(merged::add);
        }
        return merged.stream().limit(6).toList();
    }

    private static final java.util.regex.Pattern NUMERIC_DATE = java.util.regex.Pattern.compile(
            // Không khớp số tiền/số lượng: "1.5 triệu", "8.000.000đ", "2.5tr", "3.5k", "1/2 người"
            "(?<![\\d.,/])(\\d{1,2})\\s*[/\\-.]\\s*(\\d{1,2})(?:\\s*[/\\-.]\\s*(\\d{2,4}))?"
                    + "(?!\\d|[.,]\\d|\\s*(?:triệu|tr(?!\\p{L})|củ|k(?!\\p{L})|đ(?!\\p{L})|vnd|n(?!\\p{L})|người))",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE | java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);
    private static final java.util.regex.Pattern WORD_DATE = java.util.regex.Pattern.compile(
            "ngày\\s+(\\d{1,2})\\s+tháng\\s+(\\d{1,2})(?:\\s+năm\\s+(\\d{4}))?",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

    /**
     * Ngày khởi hành: ngày người dùng gõ rõ ("20/12", "ngày 20 tháng 12") thắng giá trị mô hình đoán;
     * không có thì dùng ngày mô hình trả về nếu hợp lệ; cuối cùng là ngày mai. Ngày không ghi năm
     * mà đã qua thì hiểu là năm sau; không bao giờ trả ngày trong quá khứ.
     */
    static LocalDate startDate(String prompt, String fromModel, LocalDate today) {
        LocalDate explicit = explicitDate(prompt, today);
        if (explicit != null) {
            return explicit;
        }
        if (fromModel != null) {
            try {
                LocalDate parsed = LocalDate.parse(fromModel.strip());
                if (!parsed.isBefore(today) && !parsed.isAfter(today.plusYears(2))) {
                    return parsed;
                }
            } catch (DateTimeException ignored) {
            }
        }
        return today.plusDays(1);
    }

    static LocalDate explicitDate(String prompt, LocalDate today) {
        if (prompt == null) {
            return null;
        }
        for (java.util.regex.Pattern pattern : List.of(WORD_DATE, NUMERIC_DATE)) {
            java.util.regex.Matcher m = pattern.matcher(prompt);
            while (m.find()) {
                int day = safeInt(m.group(1), 0);
                int month = safeInt(m.group(2), 0);
                if (day < 1 || day > 31 || month < 1 || month > 12) {
                    continue;
                }
                try {
                    if (m.group(3) != null) {
                        int year = safeInt(m.group(3), today.getYear());
                        LocalDate date = LocalDate.of(year < 100 ? 2000 + year : year, month, day);
                        if (!date.isBefore(today)) {
                            return date;
                        }
                        continue;
                    }
                    LocalDate date = LocalDate.of(today.getYear(), month, day);
                    return date.isBefore(today) ? date.plusYears(1) : date;
                } catch (DateTimeException ignored) {
                    // 31/02 và tương tự: bỏ qua, tìm cụm khác
                }
            }
        }
        return null;
    }

    private LocalDate today(String timezone) {
        ZoneId zone = DEFAULT_ZONE;
        try {
            if (timezone != null && !timezone.isBlank()) {
                zone = ZoneId.of(timezone);
            }
        } catch (DateTimeException ignored) {
        }
        return LocalDate.now(clock.withZone(zone));
    }

    private int clampDays(int days) {
        return Math.clamp(days, 1, tripProperties.maxDays());
    }

    private static int safeInt(String digits, int fallback) {
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            // Toàn chữ số mà vẫn lỗi là tràn số: coi như rất lớn rồi để người gọi kẹp lại.
            return digits != null && digits.matches("\\d+") ? Integer.MAX_VALUE : fallback;
        }
    }

    /**
     * Điểm đến trong CSDL khớp tên người dùng gõ, không phân biệt dấu ("Da Nang" ↔ "Đà Nẵng"):
     * ưu tiên khớp trọn tên, sau đó mới tới tên chứa chuỗi tìm (tên ngắn nhất trước).
     */
    Optional<DestinationEntity> matchDestination(String name) {
        String wanted = fold(name);
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        List<DestinationEntity> candidates = destinationRepository.findByNameContainingIgnoreCase(name.trim());
        Optional<DestinationEntity> exact = candidates.stream().filter(d -> fold(d.getName()).equals(wanted)).findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        List<DestinationEntity> all = destinationRepository.findAll();
        exact = all.stream().filter(d -> fold(d.getName()).equals(wanted)).findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        return all.stream()
                .filter(d -> fold(d.getName()).contains(wanted))
                .min(Comparator.comparingInt(d -> d.getName().length()));
    }

    static String fold(String text) {
        if (text == null) {
            return "";
        }
        String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plain.replaceAll("[^a-z0-9]+", " ").trim();
    }
}
