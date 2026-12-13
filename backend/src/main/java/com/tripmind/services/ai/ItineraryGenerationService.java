package com.tripmind.services.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripmind.configurations.properties.AiProperties;
import com.tripmind.domains.proposals.ProposalChange;
import com.tripmind.domains.models.TravelPlan;
import com.tripmind.domains.proposals.ProposalChange.PlaceRef;
import com.tripmind.domains.responses.ApplyProposalResponse;
import com.tripmind.domains.responses.PlaceResponse;
import com.tripmind.domains.responses.TripWeatherResponse;
import com.tripmind.entities.ActivityEntity;
import com.tripmind.entities.AiProposalEntity;
import com.tripmind.entities.AiToolExecutionEntity;
import com.tripmind.entities.ConversationEntity;
import com.tripmind.entities.DestinationKnowledgeEntity;
import com.tripmind.entities.TripEntity;
import com.tripmind.enums.*;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.ActivityRepository;
import com.tripmind.repositories.AiProposalRepository;
import com.tripmind.repositories.AiToolExecutionRepository;
import com.tripmind.services.*;
import com.tripmind.services.ai.tools.PlaceRatingLookup;
import com.tripmind.services.ai.tools.PlaceTools;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.tripmind.domains.ai.ItineraryJobPayload;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.redisson.api.RBlockingDeque;
import org.redisson.api.RList;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Sinh lịch trình cho chuyến mới, chạy nền (FR-609, FR-610).
 *
 * <p>Mô hình chỉ đưa ra <i>ý tưởng</i> (tên địa điểm + truy vấn tìm kiếm). Mỗi ý tưởng phải khớp
 * một kết quả tìm kiếm có thật, tên khớp ít nhất một nửa số từ, không trùng lặp và không phải
 * chỗ người dùng đã chê; không khớp thì bị loại và đếm lại (BR-509). Kết quả được ghi bằng
 * đúng luồng đề xuất → áp dụng: mỗi hoạt động truy được về đề xuất gốc và hoàn tác được.
 */
@Slf4j
@Service
public class ItineraryGenerationService {

    private static final Map<TravelStyle, Integer> PACE = Map.of(
            TravelStyle.RELAXED, 4, TravelStyle.BALANCED, 5, TravelStyle.FAST_PACED, 7);
    /** Chỗ thêm cho hoạt động bắt buộc trong ngày: đi, về, nơi ở, bữa trưa, bữa tối. */
    private static final int ESSENTIAL_SLOTS = 5;
    private static final Set<ActivityType> PLACELESS = Set.of(ActivityType.REST, ActivityType.TRANSPORT, ActivityType.OTHER);
    private static final double MIN_NAME_MATCH = 0.5;

    private final LlmGateway llm;
    private final TripService tripService;
    private final ActivityRepository activityRepository;
    private final AiProposalRepository proposalRepository;
    private final AiToolExecutionRepository executionRepository;
    private final ConversationService conversationService;
    private final ProposalApplyService applyService;
    private final PlaceService placeService;
    private final WeatherService weatherService;
    private final CostEstimator costEstimator;
    private final PlaceRatingLookup placeRatingLookup;
    private final SystemPromptBuilder promptBuilder;
    private final RateLimiter rateLimiter;
    private final AiProperties properties;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor;
    private final ActivityAlternativeService alternativeService;
    private final DestinationKnowledgeService destinationKnowledgeService;
    private final TransportLegService transportLegService;
    private final RedissonClient redissonClient;
    private final String template;

    private static final String QUEUE_NAME = "tripmind:itinerary:queue";
    private static final String PROCESSING_NAME = "tripmind:itinerary:processing";
    private static final String ACTIVE_PREFIX = "tripmind:itinerary:active:";
    private static final String JOB_KEY_PREFIX = "tripmind:itinerary:job:";
    private static final String TOPIC_PREFIX = "tripmind:itinerary:topic:";
    private static final String LOCK_PREFIX = "tripmind:itinerary:lock:";
    private static final Duration JOB_RETENTION = Duration.ofHours(2);
    private static final Duration LOCK_WAIT = Duration.ofSeconds(2);
    private static final Duration STALE_QUEUED = Duration.ofMinutes(5);
    private static final Duration SHUTDOWN_WAIT = Duration.ofSeconds(30);
    private static final Duration SSE_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration LLM_BUDGET = Duration.ofMinutes(2);

    private volatile boolean stopped = false;
    private final AtomicInteger activeJobs = new AtomicInteger();

    public ItineraryGenerationService(LlmGateway llm, TripService tripService, ActivityRepository activityRepository,
                                      AiProposalRepository proposalRepository, AiToolExecutionRepository executionRepository,
                                      ConversationService conversationService, ProposalApplyService applyService,
                                      PlaceService placeService, WeatherService weatherService, CostEstimator costEstimator,
                                      PlaceRatingLookup placeRatingLookup, SystemPromptBuilder promptBuilder,
                                      RateLimiter rateLimiter, AiProperties properties, ObjectMapper objectMapper,
                                      @Qualifier("aiExecutor") ExecutorService executor,
                                      ActivityAlternativeService alternativeService,
                                      DestinationKnowledgeService destinationKnowledgeService,
                                      TransportLegService transportLegService,
                                      RedissonClient redissonClient,
                                      @Value("classpath:prompts/generate-itinerary.md") Resource template) {
        this.llm = llm;
        this.tripService = tripService;
        this.activityRepository = activityRepository;
        this.proposalRepository = proposalRepository;
        this.executionRepository = executionRepository;
        this.conversationService = conversationService;
        this.applyService = applyService;
        this.placeService = placeService;
        this.weatherService = weatherService;
        this.costEstimator = costEstimator;
        this.placeRatingLookup = placeRatingLookup;
        this.promptBuilder = promptBuilder;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.executor = executor;
        this.alternativeService = alternativeService;
        this.destinationKnowledgeService = destinationKnowledgeService;
        this.transportLegService = transportLegService;
        this.redissonClient = redissonClient;
        try {
            this.template = template.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Khong doc duoc mau sinh lich trinh", e);
        }
    }

    @PostConstruct
    public void startWorkers() {
        recoverStaleJobs();
        // Chạy worker lắng nghe hàng đợi Redisson bằng luồng ảo (Virtual Threads)
        int workerCount = 2;
        for (int i = 0; i < workerCount; i++) {
            executor.submit(this::workerLoop);
        }
    }

    /** Dừng nhận việc mới và chờ việc đang chạy xong; việc chưa xong nằm lại danh sách đang xử lý, lần khởi động sau chạy lại. */
    @PreDestroy
    public void stopWorkers() {
        this.stopped = true;
        long deadline = System.nanoTime() + SHUTDOWN_WAIT.toNanos();
        while (activeJobs.get() > 0 && System.nanoTime() < deadline) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        if (activeJobs.get() > 0) {
            log.warn("Tat may khi con {} job sinh lich trinh dang chay; se chay lai khi khoi dong", activeJobs.get());
        }
    }

    /**
     * Lấy việc theo mẫu BLMOVE: việc được chuyển nguyên tử sang danh sách "đang xử lý" và chỉ bị
     * xoá khỏi đó khi xử lý xong, nên máy chủ chết giữa chừng không làm mất việc.
     */
    private void workerLoop() {
        RBlockingDeque<String> queue = redissonClient.getBlockingDeque(QUEUE_NAME);
        RList<String> processing = redissonClient.getList(PROCESSING_NAME);
        while (!stopped && !Thread.currentThread().isInterrupted()) {
            String jobId;
            try {
                jobId = queue.pollLastAndOfferFirstTo(PROCESSING_NAME, 1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Loi trong worker loop cua Redisson queue: {}", e.getMessage());
                continue;
            }
            if (jobId == null) {
                continue;
            }
            activeJobs.incrementAndGet();
            try {
                processJob(jobId);
                processing.remove(jobId);
            } catch (Exception e) {
                log.error("Loi khi xu ly job ID={}: {}", jobId, e.getMessage());
            } finally {
                activeJobs.decrementAndGet();
            }
        }
    }

    private void processJob(String jobId) {
        ItineraryJobPayload job = getJob(jobId);
        if (job == null) {
            log.warn("Khong tim thay job ID={} trong Redis de xu ly", jobId);
            return;
        }
        if (isTerminal(job.getState())) {
            return;
        }
        // Không đặt thời hạn giữ khoá: watchdog của Redisson gia hạn khi job còn chạy, máy chết thì khoá tự hết.
        RLock lock = redissonClient.getLock(LOCK_PREFIX + job.getTripId());
        boolean locked = false;
        try {
            locked = lock.tryLock(LOCK_WAIT.toMillis(), TimeUnit.MILLISECONDS);
            if (!locked) {
                redissonClient.<String>getBlockingDeque(QUEUE_NAME).addFirst(jobId);
                return;
            }
            run(job);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * Đưa lại vào hàng đợi các job kẹt trong danh sách "đang xử lý" của một máy đã chết: đang
     * RUNNING mà khoá chuyến không còn ai giữ, hoặc QUEUED quá lâu.
     */
    @Scheduled(fixedDelayString = "${tripmind.ai.generation-recovery-interval:PT1M}", initialDelayString = "PT1M")
    public void recoverStaleJobs() {
        try {
            RList<String> processing = redissonClient.getList(PROCESSING_NAME);
            for (String jobId : processing.readAll()) {
                ItineraryJobPayload job = getJob(jobId);
                if (job == null || isTerminal(job.getState())) {
                    processing.remove(jobId);
                    continue;
                }
                boolean unlocked = !redissonClient.getLock(LOCK_PREFIX + job.getTripId()).isLocked();
                boolean stale = "RUNNING".equals(job.getState()) ? unlocked
                        : unlocked && job.getCreatedAt() != null && job.getCreatedAt().isBefore(Instant.now().minus(STALE_QUEUED));
                if (stale && processing.remove(jobId)) {
                    job.setState("QUEUED");
                    job.setStep("Đang chạy lại sau khi máy chủ khởi động lại...");
                    saveJob(job);
                    redissonClient.<String>getBlockingDeque(QUEUE_NAME).addFirst(jobId);
                    log.warn("Dua lai job sinh lich trinh ID={} cua trip ID={} vao hang doi", jobId, job.getTripId());
                }
            }
        } catch (Exception e) {
            log.warn("Khong khoi phuc duoc job sinh lich trinh: {}", e.getMessage());
        }
    }

    /**
     * Mỗi chuyến chỉ một job đang chạy: gọi lại khi job trước chưa xong thì nhận đúng job đó
     * (cùng {@code jobId}) thay vì tạo job thứ hai.
     */
    public Map<String, Object> start(String userId, String tripId) {
        tripService.getOwnedTrip(userId, tripId);
        if (!llm.isConfigured()) {
            throw new AppException(ErrorCode.AI_NOT_CONFIGURED, "AI assistant is not configured (LLM_API_KEY or LLM_MODEL is empty)");
        }
        if (activityRepository.countByItineraryDayTripId(tripId) > 0) {
            throw new AppException(ErrorCode.TRIP_NOT_EMPTY, "Itinerary can only be generated for an empty trip");
        }
        RBucket<String> active = redissonClient.getBucket(ACTIVE_PREFIX + tripId);
        ItineraryJobPayload running = activeJob(active.get(), userId, tripId);
        if (running != null) {
            return running.toView();
        }
        rateLimiter.check("ai", userId, properties.rateLimitPerHour(), Duration.ofHours(1));

        String jobId = UUID.randomUUID().toString();
        ItineraryJobPayload job = ItineraryJobPayload.builder()
                .id(jobId)
                .userId(userId)
                .tripId(tripId)
                .createdAt(Instant.now())
                .state("QUEUED")
                .step("Đang xếp hàng trong hệ thống...")
                .progress(0.0)
                .build();
        saveJob(job);
        if (!active.setIfAbsent(jobId, JOB_RETENTION)) {
            String current = active.get();
            running = activeJob(current, userId, tripId);
            if (running != null) {
                return running.toView();
            }
            if (!active.compareAndSet(current, jobId)) {
                running = activeJob(active.get(), userId, tripId);
                if (running != null) {
                    return running.toView();
                }
            }
        }
        redissonClient.<String>getBlockingDeque(QUEUE_NAME).addFirst(jobId);
        log.info("Pushed itinerary generation job ID={} to Redisson queue for trip ID={}", jobId, tripId);
        return job.toView();
    }

    private ItineraryJobPayload activeJob(String jobId, String userId, String tripId) {
        ItineraryJobPayload job = jobId == null ? null : getJob(jobId);
        return job != null && !isTerminal(job.getState()) && userId.equals(job.getUserId()) && tripId.equals(job.getTripId())
                ? job : null;
    }

    private static boolean isTerminal(String state) {
        return "DONE".equals(state) || "FAILED".equals(state);
    }

    public Map<String, Object> status(String userId, String tripId, String jobId) {
        ItineraryJobPayload job = getJob(jobId);
        if (job == null || !job.getUserId().equals(userId) || !job.getTripId().equals(tripId)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Generation job not found: " + jobId);
        }
        return job.toView();
    }

    /** Đăng ký nghe sự kiện <b>trước</b> rồi mới đọc trạng thái hiện tại, để không lỡ sự kiện ở giữa hai bước. */
    public SseEmitter subscribe(String userId, String tripId, String jobId) {
        ItineraryJobPayload owner = getJob(jobId);
        if (owner == null || !owner.getUserId().equals(userId) || !owner.getTripId().equals(tripId)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Generation job not found: " + jobId);
        }
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT.toMillis());
        RTopic topic = redissonClient.getTopic(TOPIC_PREFIX + jobId);
        AtomicInteger listenerId = new AtomicInteger(-1);
        AtomicBoolean completed = new AtomicBoolean(false);

        Runnable cleanup = () -> {
            if (completed.compareAndSet(false, true)) {
                try {
                    if (listenerId.get() >= 0) {
                        topic.removeListener(listenerId.get());
                    }
                } catch (Exception ignored) {
                }
            }
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });
        emitter.onError(e -> cleanup.run());

        listenerId.set(topic.addListener(String.class, (channel, msgJson) -> {
            try {
                emit(emitter, objectMapper.readValue(msgJson, ItineraryJobPayload.class), cleanup);
            } catch (IOException | IllegalStateException ex) {
                cleanup.run();
            }
        }));
        if (completed.get()) {
            topic.removeListener(listenerId.get());
        }

        ItineraryJobPayload snapshot = getJob(jobId);
        try {
            emit(emitter, snapshot == null ? owner : snapshot, cleanup);
        } catch (IOException | IllegalStateException e) {
            cleanup.run();
        }
        return emitter;
    }

    private void emit(SseEmitter emitter, ItineraryJobPayload job, Runnable cleanup) throws IOException {
        String eventName = switch (job.getState()) {
            case "DONE" -> "done";
            case "FAILED" -> "error";
            default -> "progress";
        };
        emitter.send(SseEmitter.event().name(eventName).data(job.toView(), MediaType.APPLICATION_JSON));
        if (isTerminal(job.getState())) {
            cleanup.run();
            emitter.complete();
        }
    }

    private void updateJob(ItineraryJobPayload job, String state, String step, double progress) {
        job.setState(state);
        job.setStep(step);
        job.setProgress(progress);
        saveJob(job);
        if (isTerminal(state)) {
            try {
                RBucket<String> active = redissonClient.getBucket(ACTIVE_PREFIX + job.getTripId());
                if (job.getId().equals(active.get())) {
                    active.delete();
                }
            } catch (Exception e) {
                log.warn("Khong xoa duoc danh dau job dang chay cua trip ID={}: {}", job.getTripId(), e.getMessage());
            }
        }
        publishJobEvent(job);
    }

    private void saveJob(ItineraryJobPayload job) {
        try {
            RBucket<String> bucket = redissonClient.getBucket(JOB_KEY_PREFIX + job.getId());
            String json = objectMapper.writeValueAsString(job);
            bucket.set(json, JOB_RETENTION);
        } catch (Exception e) {
            log.error("Loi khi luu job vao Redisson: {}", e.getMessage());
        }
    }

    private ItineraryJobPayload getJob(String jobId) {
        try {
            RBucket<String> bucket = redissonClient.getBucket(JOB_KEY_PREFIX + jobId);
            String json = bucket.get();
            if (json != null) {
                return objectMapper.readValue(json, ItineraryJobPayload.class);
            }
        } catch (Exception e) {
            log.error("Loi khi doc job tu Redisson: {}", e.getMessage());
        }
        return null;
    }

    private void publishJobEvent(ItineraryJobPayload job) {
        try {
            RTopic topic = redissonClient.getTopic(TOPIC_PREFIX + job.getId());
            String json = objectMapper.writeValueAsString(job);
            topic.publish(json);
        } catch (Exception e) {
            log.warn("Loi khi publish event len Redisson topic: {}", e.getMessage());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Plan(List<PlanDay> days) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlanDay(Integer dayNumber, List<PlanItem> items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PlanItem(String title, String activityType, String placeId, String placeName, String searchQuery, String startTime,
                    String endTime, String notes, Long estimatedCost) {
    }

    record Rejected(int dayNumber, String title, String placeName, String reason) {
    }

    record PoolPlace(String code, String category, PlaceResponse place, double score) {
    }

    private record PoolQuery(String category, String label, String query, int limit) {
    }

    // Điểm Bayes: kéo điểm sao về mức trung bình khi ít lượt đánh giá
    private static final double PRIOR_RATING = 4.0;
    private static final int PRIOR_VOTES = 30;

    void run(ItineraryJobPayload job) {
        String proposalId = null;
        try {
            updateJob(job, "RUNNING", "Đang đọc thông tin chuyến đi...", 0.1);
            TripEntity trip = tripService.getOwnedTrip(job.getUserId(), job.getTripId());
            ConversationEntity conversation = conversationService.openOrCreate(job.getUserId(), job.getTripId(), null,
                    "Sinh lịch trình tự động");
            int pace = trip.getTravelStyle() == null ? PACE.get(TravelStyle.BALANCED) : PACE.get(trip.getTravelStyle());
            int maxPerDay = Math.max(3, pace
                    - (trip.getGroupProfile() != null && trip.getGroupProfile().needsGentlePace() ? 1 : 0));

            updateJob(job, "RUNNING", "Đang tìm địa điểm nổi bật từ Google Places...", 0.2);
            List<String> executionIds = new ArrayList<>();
            Map<String, PoolPlace> pool = buildPool(trip, conversation.getId(), executionIds);

            updateJob(job, "RUNNING", "Đang lên ý tưởng lịch trình...", 0.4);
            TransportLegService.Leg leg = transportLegService.forTrip(trip).orElse(null);
            Plan plan = askModel(trip, maxPerDay, pool, leg);

            updateJob(job, "RUNNING", "Đang tìm địa điểm có thật...", 0.6);
            List<Rejected> rejected = new ArrayList<>();
            List<ProposalChange> changes = verify(trip, plan, pool, maxPerDay, conversation.getId(), executionIds, rejected, leg);
            if (changes.isEmpty()) {
                throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "No verifiable activity in the generated plan");
            }
            changes = capBudgetOverrun(changes, trip);

            updateJob(job, "RUNNING", "Đang ghi lịch trình...", 0.9);
            Map<String, Object> evidence = new LinkedHashMap<>();
            evidence.put("reason", "Sinh lịch trình tự động cho chuyến mới");
            evidence.put("toolExecutionIds", executionIds);
            evidence.put("rejected", rejected);
            AiProposalEntity proposal = proposalRepository.save(AiProposalEntity.builder()
                    .tripId(trip.getId())
                    .conversationId(conversation.getId())
                    .summary("Lịch trình tự động " + trip.lengthInDays() + " ngày: " + changes.size() + " hoạt động")
                    .changes(ProposalChange.toJson(objectMapper, changes))
                    .estimatedCostDelta(changes.stream().mapToLong(c -> c instanceof ProposalChange.Add a && a.estimatedCost() != null ? a.estimatedCost() : 0).sum())
                    .travelTimeDelta(0)
                    .status(ProposalStatus.PENDING)
                    .kind(ProposalKind.ITINERARY)
                    .evidence(objectMapper.valueToTree(evidence))
                    .expiresAt(Instant.now().plus(properties.proposalTtl()))
                    .build());
            proposalId = proposal.getId();
            // Chuyến còn trống được kiểm lại dưới khoá dòng chuyến, trong cùng giao dịch ghi.
            ApplyProposalResponse applied = applyService.apply(job.getUserId(), job.getTripId(), proposal.getId(),
                    PlaceAdoption.AI_GENERATE, true);
            generateAlternatives(trip.getId());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("proposalId", proposal.getId());
            result.put("activitiesCreated", applied.getApplied());
            result.put("rejectedCount", rejected.size());
            result.put("rejected", rejected);
            result.put("undoAvailableUntil", applied.getUndoAvailableUntil());
            job.setResult(result);
            updateJob(job, "DONE", "Hoàn tất", 1.0);
            log.info("Generated {} activities for trip ID={} ({} rejected)", applied.getApplied(), trip.getId(), rejected.size());
        } catch (AppException e) {
            discardProposal(proposalId);
            job.setError(e.getErrorCode().name() + ": " + e.getMessage());
            updateJob(job, "FAILED", "Không sinh được lịch trình", job.getProgress());
            log.warn("Sinh lich trinh that bai cho trip ID={}: {}", job.getTripId(), e.getMessage());
        } catch (Exception e) {
            discardProposal(proposalId);
            job.setError("INTERNAL_SERVER_ERROR");
            updateJob(job, "FAILED", "Không sinh được lịch trình", job.getProgress());
            log.error("Sinh lich trinh loi", e);
        }
    }

    /** Job lỗi sau khi đã lưu đề xuất: đề xuất không còn áp dụng được, chuyển EXPIRED thay vì để PENDING mồ côi. */
    private void discardProposal(String proposalId) {
        if (proposalId == null) {
            return;
        }
        try {
            proposalRepository.findById(proposalId)
                    .filter(p -> p.getStatus() == ProposalStatus.PENDING)
                    .ifPresent(p -> {
                        p.setStatus(ProposalStatus.EXPIRED);
                        proposalRepository.save(p);
                    });
        } catch (RuntimeException e) {
            log.warn("Khong huy duoc de xuat ID={} cua job loi: {}", proposalId, e.getMessage());
        }
    }

    /** Lựa chọn thay thế cho ăn uống / lưu trú; đọc hoạt động kèm địa điểm một lần, an toàn ngoài giao dịch. */
    private void generateAlternatives(String tripId) {
        for (ActivityEntity act : activityRepository.findWithPlacesByTripId(tripId)) {
            if (act.getActivityType() != ActivityType.FOOD && act.getActivityType() != ActivityType.ACCOMMODATION) {
                continue;
            }
            try {
                alternativeService.generateForActivity(act.getId());
            } catch (RuntimeException ex) {
                log.warn("Loi khi sinh lua chon thay the cho hoat dong ID={}: {}", act.getId(), ex.getMessage());
            }
        }
    }

    private static String destinationName(TripEntity trip) {
        return trip.getDestination() == null || trip.getDestination().getName() == null ? "" : trip.getDestination().getName();
    }

    private static final long VND_MAX_OVERRUN = 3_000_000L;
    private static final long VND_MIN_OVERRUN = 1_000_000L;
    private static final long VND_TARGET_OVERRUN = 2_000_000L;

    /** Lấy địa điểm thật từ Google Places theo từng nhóm, xếp hạng rồi gán mã P1, P2... */
    private Map<String, PoolPlace> buildPool(TripEntity trip, String conversationId, List<String> executionIds) {
        int days = trip.lengthInDays();
        boolean tightBudget = isTightBudget(trip);
        String foodBase = tightBudget ? "quán ăn bình dân đặc sản ngon" : "nhà hàng đặc sản ngon";
        String lodgingQuery = tightBudget ? "homestay nhà nghỉ khách sạn giá rẻ" : "khách sạn tốt";
        List<PoolQuery> queries = new ArrayList<>(List.of(
                new PoolQuery("ATTRACTION", "tham quan", "điểm tham quan nổi tiếng", Math.min(20, 3 * days + 3)),
                new PoolQuery("ATTRACTION", "tham quan", "địa điểm du lịch đẹp", 0),
                new PoolQuery("FOOD", "nhà hàng", PlaceTools.withDietaryKeywords(foodBase, trip.getGroupProfile()),
                        Math.min(12, 2 * days + 2)),
                new PoolQuery("CAFE", "cà phê", "quán cà phê đẹp", Math.min(8, days + 2)),
                new PoolQuery("LODGING", "lưu trú", lodgingQuery, 4)));
        trip.getPreferences().stream().limit(3)
                .forEach(pref -> queries.add(new PoolQuery("ATTRACTION", "tham quan", "địa điểm " + pref, 0)));
        Set<String> disliked = placeRatingLookup.dislikedExternalIds(trip.getUser().getId());
        String destination = destinationName(trip);

        Map<String, Map<String, PlaceResponse>> byCategory = new LinkedHashMap<>();
        Map<String, PoolQuery> limits = new LinkedHashMap<>();
        for (PoolQuery q : queries) {
            limits.merge(q.category(), q, (a, b) -> a.limit() >= b.limit() ? a : b);
            long started = System.nanoTime();
            List<PlaceResponse> results;
            ToolExecutionStatus status = ToolExecutionStatus.OK;
            String error = null;
            try {
                results = placeService.searchPlaces(q.query(), destination);
            } catch (RuntimeException e) {
                results = List.of();
                status = ToolExecutionStatus.ERROR;
                error = e.getMessage();
            }
            Map<String, PlaceResponse> bucket = byCategory.computeIfAbsent(q.category(), k -> new LinkedHashMap<>());
            results.stream()
                    .filter(p -> p.getExternalId() != null && p.getRating() != null && !disliked.contains(p.getExternalId()))
                    .filter(p -> fitsCategory(p, q.category()))
                    .forEach(p -> bucket.putIfAbsent(p.getExternalId(), p));
            AiToolExecutionEntity saved = executionRepository.save(AiToolExecutionEntity.builder()
                    .conversationId(conversationId)
                    .tripId(trip.getId())
                    .userId(trip.getUser().getId())
                    .toolName("search_places")
                    .arguments(objectMapper.valueToTree(Map.of("query", q.query(), "category", q.category())))
                    .result(objectMapper.valueToTree(Map.of("candidates", results.stream().map(PlaceResponse::getName).toList())))
                    .status(status)
                    .errorMessage(error)
                    .executionTimeMs((int) ((System.nanoTime() - started) / 1_000_000))
                    .build());
            executionIds.add(saved.getId());
        }

        // Tri thức cộng đồng chỉ được dùng khi khớp một địa điểm có thật; không khớp thì bỏ (BR-509).
        Map<String, PlaceResponse> communityCandidates = new LinkedHashMap<>();
        try {
            for (DestinationKnowledgeEntity k : destinationKnowledgeService.getActiveKnowledgeEntities(trip.getDestination())) {
                String pName = k.getPlaceName();
                if (pName == null || pName.isBlank()) {
                    continue;
                }
                try {
                    placeService.searchPlaces(pName.trim(), destination).stream()
                            .filter(p -> p.getExternalId() != null && p.getName() != null && !disliked.contains(p.getExternalId()))
                            .filter(p -> nameMatch(pName, p.getName()) >= MIN_NAME_MATCH
                                    || p.getName().toLowerCase(Locale.ROOT).contains(pName.trim().toLowerCase(Locale.ROOT)))
                            .findFirst()
                            .ifPresent(p -> communityCandidates.putIfAbsent(p.getExternalId(), p));
                } catch (RuntimeException e) {
                    log.debug("Khong tra duoc dia diem cong dong '{}': {}", pName, e.getMessage());
                }
            }
        } catch (Exception ex) {
            log.warn("Loi khi tra cuu dia diem tu tri thuc cong dong cho trip ID={}: {}", trip.getId(), ex.getMessage());
        }

        Map<String, PoolPlace> pool = new LinkedHashMap<>();
        Set<String> taken = new HashSet<>();

        // 1. Ưu tiên đưa các địa điểm từ cộng đồng/dataset vào đầu danh sách pool với mã P1, P2...
        for (PlaceResponse cp : communityCandidates.values()) {
            taken.add(cp.getExternalId());
            String code = "P" + (pool.size() + 1);
            pool.put(code, new PoolPlace(code, "gợi ý cộng đồng", cp, 1000.0));
        }

        // 2. Tiếp tục đưa các địa điểm tìm được từ Google Places theo các nhóm
        for (Map.Entry<String, Map<String, PlaceResponse>> entry : byCategory.entrySet()) {
            PoolQuery q = limits.get(entry.getKey());
            entry.getValue().values().stream()
                    .filter(p -> !taken.contains(p.getExternalId()))
                    .sorted(Comparator.comparingDouble((PlaceResponse p) -> poolScore(p, tightBudget)).reversed())
                    .limit(q.limit())
                    .forEach(p -> {
                        taken.add(p.getExternalId());
                        String code = "P" + (pool.size() + 1);
                        pool.put(code, new PoolPlace(code, q.label(), p, poolScore(p, tightBudget)));
                    });
        }
        log.info("Kho dia diem cho trip ID={}: {} dia diem (trong do {} tu dataset cong dong)",
                trip.getId(), pool.size(), communityCandidates.size());
        return pool;
    }

    static double popularity(PlaceResponse p) {
        double rating = p.getRating() == null ? 0 : p.getRating().doubleValue();
        int votes = p.getUserRatingsTotal() == null ? 0 : p.getUserRatingsTotal();
        return (votes * rating + PRIOR_VOTES * PRIOR_RATING) / (votes + PRIOR_VOTES);
    }

    private static double poolScore(PlaceResponse p, boolean tightBudget) {
        double score = popularity(p);
        if (!tightBudget || p.getPriceLevel() == null) {
            return score;
        }
        return switch (p.getPriceLevel()) {
            case 0, 1 -> score + 1.0;
            case 3, 4 -> score - 1.5;
            default -> score;
        };
    }

    private static boolean isTightBudget(TripEntity trip) {
        if (trip.getBudgetPreference() == BudgetPreference.BUDGET) {
            return true;
        }
        Long budget = trip.getBudget();
        if (budget == null || budget <= 0) {
            return false;
        }
        int days = Math.max(1, trip.lengthInDays());
        int travelers = Math.max(1, trip.getTravelers());
        String currency = trip.getCurrency() == null ? "VND" : trip.getCurrency().toUpperCase(Locale.ROOT);
        long baselinePerPersonDay = "USD".equals(currency) ? 35L : 600_000L;
        return budget < (long) days * travelers * baselinePerPersonDay;
    }

    private static boolean fitsCategory(PlaceResponse p, String category) {
        return switch (category) {
            case "FOOD" -> isRestaurantPlace(p) && !isLodgingPlace(p);
            case "CAFE" -> isCafeOrDrinkPlace(p);
            case "LODGING" -> isLodgingPlace(p);
            default -> !isRestaurantPlace(p) && !isCafeOrDrinkPlace(p) && !isLodgingPlace(p);
        };
    }

    private static String describePool(Map<String, PoolPlace> pool) {
        if (pool.isEmpty()) {
            return "(Không lấy được dữ liệu Google Places, hãy tự đề xuất địa điểm có thật.)";
        }
        return pool.values().stream()
                .map(pp -> {
                    PlaceResponse p = pp.place();
                    boolean isComm = pp.category().contains("cộng đồng");
                    return pp.code() + " [" + pp.category() + "] " + p.getName()
                            + (isComm ? " (Kinh nghiệm thực tế từ cộng đồng du lịch)" : "")
                            + (p.getRating() != null && !isComm ? " — " + p.getRating() + "★, " + (p.getUserRatingsTotal() == null ? 0 : p.getUserRatingsTotal()) + " đánh giá" : "")
                            + (p.getPriceLevel() == null ? "" : ", mức giá " + p.getPriceLevel() + "/4")
                            + (p.getAddress() == null ? "" : ", " + p.getAddress());
                })
                .collect(Collectors.joining("\n"));
    }

    private Plan askModel(TripEntity trip, int maxPerDay, Map<String, PoolPlace> pool, TransportLegService.Leg leg) {
        TripWeatherResponse weather = weatherService.forTrip(trip);
        String weatherText = weather.getDays().isEmpty() ? "Không có số liệu."
                : weather.getDays().stream()
                .map(d -> "Ngày " + d.getDayNumber() + ": " + d.getSummary() + ", " + d.getTempMin() + "–" + d.getTempMax()
                        + "°C, khả năng mưa " + d.getPrecipitationProbability() + "% (" + d.getSource() + ")")
                .collect(Collectors.joining("\n"));
        List<String> disliked = placeRatingLookup.dislikedNames(trip.getUser().getId());
        String destKnowledge = destinationKnowledgeService.getFormattedKnowledgeForPrompt(trip.getDestination());
        String currency = trip.getCurrency() != null ? trip.getCurrency() : "VND";
        String system = template
                .replace("{tripSummary}", promptBuilder.tripSummary(trip))
                .replace("{groupSummary}", promptBuilder.groupSummary(trip))
                .replace("{transportFacts}", leg == null
                        ? "(Không có nơi xuất phát hoặc không tra được tuyến: ước tính theo quãng đường thật, ghi rõ là ước tính.)"
                        : TransportLegService.describe(leg, trip.getTravelPlan().transportMode()))
                .replace("{weather}", weatherText)
                .replace("{places}", describePool(pool))
                .replace("{disliked}", disliked.isEmpty() ? "(không có)" : String.join(", ", disliked))
                .replace("{destinationKnowledge}", destKnowledge.isBlank() ? "(Chưa có mẹo cụ thể)" : destKnowledge)
                .replace("{maxPerDay}", String.valueOf(maxPerDay))
                .replace("{days}", String.valueOf(trip.lengthInDays()))
                .replace("{nights}", String.valueOf(Math.max(0, trip.lengthInDays() - 1)))
                .replace("{travelers}", String.valueOf(trip.getTravelers()))
                .replace("{currency}", currency)
                .replace("{budgetGuidance}", budgetGuidance(trip, currency));
        String text = LlmGateway.text(llm.call(new Prompt(List.of(new SystemMessage(system), new UserMessage("Lập lịch trình.")),
                OpenAiChatOptions.builder().build()), Instant.now().plus(LLM_BUDGET)));
        if (text == null || text.isBlank()) {
            throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "Model returned an empty plan");
        }
        return parsePlan(text);
    }

    /**
     * Đọc kế hoạch một cách khoan dung: một ngày / một mục hỏng thì bỏ mục đó, không bỏ cả kế
     * hoạch; các khối trùng {@code dayNumber} được gộp (giới hạn mỗi ngày áp trên tổng đã gộp).
     */
    Plan parsePlan(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        JsonNode days;
        try {
            if (start < 0 || end <= start) {
                throw new IllegalArgumentException("No JSON found in response");
            }
            days = objectMapper.readTree(text.substring(start, end + 1)).get("days");
        } catch (Exception e) {
            log.error("Khong doc duoc plan tu AI: {}. Raw text: {}", e.getMessage(), text);
            throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "Model returned an unreadable plan");
        }
        if (days == null || !days.isArray()) {
            throw new AppException(ErrorCode.AI_PROVIDER_ERROR, "Model returned a plan without days");
        }
        Map<Integer, List<PlanItem>> merged = new TreeMap<>();
        for (JsonNode day : days) {
            int dayNumber = day == null ? -1 : day.path("dayNumber").asInt(-1);
            JsonNode items = day == null ? null : day.get("items");
            if (dayNumber < 1 || items == null || !items.isArray()) {
                continue;
            }
            for (JsonNode item : items) {
                if (item != null && item.isObject()) {
                    merged.computeIfAbsent(dayNumber, d -> new ArrayList<>()).add(new PlanItem(field(item, "title"),
                            field(item, "activityType"), field(item, "placeId"), field(item, "placeName"),
                            field(item, "searchQuery"), field(item, "startTime"), field(item, "endTime"),
                            field(item, "notes"), amount(item.get("estimatedCost"))));
                }
            }
        }
        return new Plan(merged.entrySet().stream().map(e -> new PlanDay(e.getKey(), e.getValue())).toList());
    }

    private static String field(JsonNode node, String name) {
        JsonNode v = node.get(name);
        return v == null || v.isNull() || v.isContainerNode() ? null : v.asText();
    }

    private static Long amount(JsonNode v) {
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isIntegralNumber() && v.canConvertToLong()) {
            return v.asLong();
        }
        if (v.isNumber()) {
            return (long) v.asDouble();
        }
        String digits = v.asText().replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 15) {
            return null;
        }
        return Long.parseLong(digits);
    }

    private List<ProposalChange> verify(TripEntity trip, Plan plan, Map<String, PoolPlace> pool, int maxPerDay, String conversationId,
                                        List<String> executionIds, List<Rejected> rejected, TransportLegService.Leg leg) {
        Set<String> disliked = placeRatingLookup.dislikedExternalIds(trip.getUser().getId());
        Set<String> used = new HashSet<>();
        List<ProposalChange> changes = new ArrayList<>();
        int days = trip.lengthInDays();
        for (PlanDay day : plan.days()) {
            if (day.dayNumber() == null || day.dayNumber() < 1 || day.dayNumber() > days || day.items() == null) {
                continue;
            }
            // Nhịp độ (maxPerDay) chỉ giới hạn hoạt động trải nghiệm; bữa chính, nơi ở và chặng đi/về là
            // bắt buộc nên không bị cắt vì "ngày đã đầy". Trần cứng chặn mô hình xếp quá dày.
            int kept = 0;
            int total = 0;
            for (PlanItem item : day.items()) {
                if (item.title() == null || item.title().isBlank()) {
                    continue;
                }
                ActivityType type = parseType(item.activityType());
                boolean essential = type == ActivityType.TRANSPORT || type == ActivityType.ACCOMMODATION
                        || isMainMealActivity(item.title(), item.notes(), type);
                if ((!essential && kept >= maxPerDay) || total >= maxPerDay + ESSENTIAL_SLOTS) {
                    rejected.add(new Rejected(day.dayNumber(), item.title(), item.placeName(), "DAY_FULL"));
                    continue;
                }
                String query = firstNonBlank(item.searchQuery(), item.placeName());
                PoolPlace pooled = item.placeId() == null ? null : pool.get(item.placeId().trim().toUpperCase());
                if (pooled != null && used.contains(pooled.place().getExternalId()) && type != ActivityType.ACCOMMODATION) {
                    // Không lặp quán ăn/điểm tham quan; riêng nơi ở được lặp cho các đêm sau.
                    pooled = null;
                }
                PlaceRef place = null;
                if (pooled != null) {
                    PlaceResponse p = pooled.place();
                    used.add(p.getExternalId());
                    place = new PlaceRef(p.getProvider(), p.getExternalId(), p.getName(), p.getLatitude(), p.getLongitude(),
                            p.getPriceLevel());
                } else if (query != null || (item.placeName() != null && !item.placeName().isBlank())) {
                    Optional<PlaceResponse> match = findReal(trip, query, item.placeName(), type, item.title(), item.notes(),
                            disliked, used, conversationId, executionIds);
                    if (match.isPresent()) {
                        PlaceResponse p = match.get();
                        used.add(p.getExternalId());
                        place = new PlaceRef(p.getProvider(), p.getExternalId(), p.getName(), p.getLatitude(), p.getLongitude(),
                                p.getPriceLevel());
                    } else if (type == ActivityType.SIGHTSEEING || pool.isEmpty()) {
                        place = null;
                    } else {
                        rejected.add(new Rejected(day.dayNumber(), item.title(), item.placeName(), "PLACE_NOT_FOUND"));
                        continue;
                    }
                } else {
                    if (!PLACELESS.contains(type) && type != ActivityType.SIGHTSEEING) {
                        rejected.add(new Rejected(day.dayNumber(), item.title(), null, "NO_PLACE"));
                        continue;
                    }
                }
                LocalTime start = parseTime(item.startTime());
                LocalTime end = parseTime(item.endTime());
                if (start != null && end != null && end.isBefore(start)) {
                    end = null;
                }
                // Phase 1: Contextual AI Market Estimation with Google Price Level benchmark sanity check
                Long cost = null;
                CostSource costSource = null;
                Long aiCost = item.estimatedCost();
                if (aiCost != null && aiCost < 0) {
                    aiCost = null;
                }

                if (place != null && place.priceLevel() != null) {
                    var googleEst = costEstimator.estimate(
                            place.priceLevel(), type, trip.getTravelers(), trip.getCurrency());
                    if (googleEst.getSuggested() != null) {
                        long googleSuggested = googleEst.getSuggested();
                        long googleMin = googleEst.getMin() != null ? googleEst.getMin() : 0;
                        long googleMax = googleEst.getMax() != null ? googleEst.getMax() : Long.MAX_VALUE;

                        if (aiCost != null && aiCost > 0) {
                            // If AI cost is within reasonable bound (0.4 * min to 1.8 * max), trust AI's nuanced contextual market price!
                            if (aiCost >= (long) (googleMin * 0.4) && aiCost <= (long) (googleMax * 1.8)) {
                                cost = aiCost;
                                costSource = CostSource.AI;
                            } else {
                                // Clamp to Google benchmark boundaries
                                cost = Math.clamp(aiCost, googleMin, googleMax);
                                costSource = CostSource.PRICE_LEVEL;
                            }
                        } else {
                            cost = googleSuggested;
                            costSource = CostSource.PRICE_LEVEL;
                        }
                    } else {
                        // Google does not price this activity type (e.g. ACCOMMODATION, TRANSPORT)
                        if (aiCost != null) {
                            cost = aiCost;
                            costSource = CostSource.AI;
                        }
                    }
                } else {
                    // No Google price_level available (or placeless activity like transport/rest)
                    if (aiCost != null) {
                        cost = aiCost;
                        costSource = CostSource.AI;
                    }
                }

                String activityTitle = truncate(item.title().strip(), 200);
                if (place != null) {
                    activityTitle = titleWithPlace(activityTitle, type, place.name());
                }
                String reasonStr = place == null ? null : pooled != null
                        ? (pooled.category().contains("cộng đồng")
                                ? "Gợi ý từ cộng đồng: " + pooled.place().getName()
                                : "Google Places: " + pooled.place().getRating() + "★, " + pooled.place().getUserRatingsTotal() + " đánh giá")
                        : "Khớp địa điểm thật: " + place.name();
                changes.add(new ProposalChange.Add(day.dayNumber(), activityTitle, type, place, start,
                        end, cost, costSource, item.notes(), reasonStr));
                total++;
                if (!essential) {
                    kept++;
                }
            }
        }
        // C1: giờ chặng đi/về theo dữ kiện thật, bỏ hoạt động lúc còn trên xe, rồi mới bù đêm và bữa ăn
        TravelPlan travelPlan = trip.getTravelPlan() == null ? TravelPlan.empty() : trip.getTravelPlan();
        ItineraryTransportFixer.Presence presence = ItineraryTransportFixer.enforce(changes, days, leg,
                travelPlan.transportMode(), trip.getGroupProfile(), travelPlan.arrivalTime() != null,
                travelPlan.departureTime() != null, rejected);
        ItineraryTransportFixer.fixLateSunrise(changes, rejected);
        fillMissingNights(changes, days, presence.transitNights());
        List<PlaceRef> restaurants = pool.values().stream()
                .filter(pp -> "nhà hàng".equals(pp.category()))
                .sorted(Comparator.comparingDouble(PoolPlace::score).reversed())
                .map(pp -> new PlaceRef(pp.place().getProvider(), pp.place().getExternalId(), pp.place().getName(),
                        pp.place().getLatitude(), pp.place().getLongitude(), pp.place().getPriceLevel()))
                .toList();
        ItineraryTransportFixer.fillMissingMeals(changes, days, presence, restaurants,
                place -> costEstimator.estimate(place.priceLevel(), ActivityType.FOOD, trip.getTravelers(), trip.getCurrency())
                        .getSuggested());
        ItineraryTransportFixer.separateCheckIn(changes);
        sortByDayAndTime(changes);
        return changes;
    }

    /**
     * Tiêu đề phải nhắc đúng địa điểm đã gắn. Bữa ăn và nơi ở dạng "Ăn trưa tại X" thì thay X bằng tên thật,
     * vì X có thể là quán khác hoặc "khách sạn" chung chung; còn lại thì ghi thêm tên trong ngoặc.
     */
    static String titleWithPlace(String title, ActivityType type, String placeName) {
        if (title.toLowerCase().contains(placeName.toLowerCase())) {
            return title;
        }
        int at = title.toLowerCase().indexOf(" tại ");
        if (at > 0 && (type == ActivityType.FOOD || type == ActivityType.ACCOMMODATION)) {
            return truncate(title.substring(0, at) + " tại " + placeName, 200);
        }
        return title + " (" + placeName + ")";
    }

    /**
     * Chuyến N ngày có N-1 đêm; mô hình hay chỉ xếp nơi ở cho đêm đầu. Đêm nào (ngày 1..N-1) thiếu
     * hoạt động ACCOMMODATION thì chép nơi ở gần nhất trước đó (cùng địa điểm, cùng giá một đêm)
     * sang, để lịch trình có chỗ ngủ và dự toán tính đủ số đêm. Không có nơi ở nào thì không bịa.
     */
    /**
     * Thứ tự hoạt động trong ngày theo giờ bắt đầu (ổn định; mục không có giờ giữ vị trí tương đối và
     * xếp sau). Mô hình đôi khi trả "nhận phòng 08:30" trước "săn mây 05:30".
     */
    static void sortByDayAndTime(List<ProposalChange> changes) {
        if (!changes.stream().allMatch(c -> c instanceof ProposalChange.Add)) {
            return;
        }
        changes.sort(Comparator.comparingInt((ProposalChange c) -> ((ProposalChange.Add) c).dayNumber())
                .thenComparing(c -> ((ProposalChange.Add) c).startTime(),
                        Comparator.nullsLast(Comparator.naturalOrder())));
    }

    static void fillMissingNights(List<ProposalChange> changes, int days) {
        fillMissingNights(changes, days, Set.of());
    }

    /** @param transitNights đêm ngủ trên xe/tàu theo chặng đi đã hậu kiểm, không thêm nơi ở */
    static void fillMissingNights(List<ProposalChange> changes, int days, Set<Integer> transitNights) {
        Map<Integer, ProposalChange.Add> lodgingByDay = new HashMap<>();
        for (ProposalChange change : changes) {
            if (change instanceof ProposalChange.Add add && add.activityType() == ActivityType.ACCOMMODATION) {
                lodgingByDay.putIfAbsent(add.dayNumber(), add);
            }
        }
        if (lodgingByDay.isEmpty()) {
            return;
        }
        Set<Integer> overnightTravel = new HashSet<>(transitNights);
        for (ProposalChange change : changes) {
            // Chặng xuất phát buổi tối mà không kết thúc trong ngày (xe/tàu đêm): đêm đó ngủ trên xe
            if (change instanceof ProposalChange.Add add && add.activityType() == ActivityType.TRANSPORT
                    && add.startTime() != null && !add.startTime().isBefore(LocalTime.of(17, 0))
                    && (add.endTime() == null || add.endTime().isBefore(add.startTime()))) {
                overnightTravel.add(add.dayNumber());
            }
        }
        ProposalChange.Add last = null;
        for (int day = 1; day < days; day++) {
            ProposalChange.Add own = lodgingByDay.get(day);
            if (own != null) {
                last = own;
                continue;
            }
            if (overnightTravel.contains(day)) {
                continue;
            }
            ProposalChange.Add source = last != null ? last
                    : lodgingByDay.entrySet().stream().min(Map.Entry.comparingByKey()).map(Map.Entry::getValue).orElseThrow();
            String name = source.place() != null ? source.place().name() : "nơi ở đêm trước";
            changes.add(new ProposalChange.Add(day, truncate("Nghỉ đêm tại " + name, 200), ActivityType.ACCOMMODATION,
                    source.place(), LocalTime.of(21, 0), null, source.estimatedCost(), source.costSource(),
                    "Tiếp tục ở " + name + " đêm thứ " + day + ".", "Bổ sung đêm nghỉ còn thiếu"));
            last = source;
        }
    }

    private static String budgetGuidance(TripEntity trip, String currency) {
        Long budget = trip.getBudget();
        if (budget == null || budget <= 0) {
            return "* Ước lượng chi phí theo mặt bằng giá phổ thông tại địa phương.";
        }
        if ("VND".equalsIgnoreCase(currency)) {
            return "* RÀNG BUỘC NGÂN SÁCH: Ngân sách chuyến đi là " + budget + " VND. "
                    + "Ưu tiên chọn quán ăn bình dân, cà phê giá phải chăng, điểm tham quan miễn phí/vé rẻ và nơi ở tiết kiệm. "
                    + "Cố gắng giữ tổng `estimatedCost` của toàn lịch trình bám sát ngân sách; nếu ngân sách quá eo hẹp so với số ngày và số người, "
                    + "chỉ được vượt ngân sách tối đa khoảng 1.000.000 - 3.000.000 VND.";
        }
        return "* RÀNG BUỘC NGÂN SÁCH: Ngân sách chuyến đi là " + budget + " " + currency + ". "
                + "Ưu tiên chọn địa điểm phù hợp túi tiền để tổng `estimatedCost` bám sát ngân sách (chỉ vượt nhẹ tối đa 20–30% nếu bất khả kháng).";
    }

    /**
     * Kẹp phần vượt ngân sách của lịch trình sinh tự động để tổng dự toán không vọt quá xa
     * ngân sách (tối đa vượt khoảng 1–3 triệu VND với VND, hoặc 15–30% với ngoại tệ).
     */
    static List<ProposalChange> capBudgetOverrun(List<ProposalChange> changes, TripEntity trip) {
        Long budget = trip == null ? null : trip.getBudget();
        if (budget == null || budget <= 0 || changes == null || changes.isEmpty()) {
            return changes;
        }
        long total = 0;
        List<Integer> pricedIndices = new ArrayList<>();
        for (int i = 0; i < changes.size(); i++) {
            if (changes.get(i) instanceof ProposalChange.Add add && add.estimatedCost() != null && add.estimatedCost() > 0) {
                total += add.estimatedCost();
                pricedIndices.add(i);
            }
        }
        if (pricedIndices.isEmpty()) {
            return changes;
        }

        String currency = trip.getCurrency() == null ? "VND" : trip.getCurrency().toUpperCase(Locale.ROOT);
        boolean isVnd = "VND".equals(currency);
        long minOverrun = isVnd ? VND_MIN_OVERRUN : Math.max(10L, Math.round(budget * 0.15));
        long maxOverrun = isVnd ? VND_MAX_OVERRUN : Math.max(20L, Math.round(budget * 0.30));
        long targetOverrun = isVnd ? VND_TARGET_OVERRUN : Math.round((minOverrun + maxOverrun) / 2.0);

        long maxAllowed = budget + maxOverrun;
        if (total <= maxAllowed) {
            return changes;
        }

        long minAllowed = budget + minOverrun;
        long targetTotal = budget + targetOverrun;
        long step = isVnd ? (targetTotal >= 1_000_000L ? 10_000L : 1_000L) : 1L;
        double ratio = (double) targetTotal / total;

        long[] orig = new long[pricedIndices.size()];
        long[] scaled = new long[pricedIndices.size()];
        long adjustedTotal = 0;
        for (int k = 0; k < pricedIndices.size(); k++) {
            ProposalChange.Add add = (ProposalChange.Add) changes.get(pricedIndices.get(k));
            orig[k] = add.estimatedCost();
            long value = Math.round((orig[k] * ratio) / step) * step;
            if (orig[k] >= step && value == 0) {
                value = step;
            }
            scaled[k] = value;
            adjustedTotal += value;
        }

        // Bảo đảm tổng nằm gọn trong [minAllowed, maxAllowed] sau làm tròn.
        while (adjustedTotal > maxAllowed) {
            int best = -1;
            for (int k = 0; k < scaled.length; k++) {
                if (scaled[k] > 0 && (best < 0 || scaled[k] > scaled[best])) {
                    best = k;
                }
            }
            if (best < 0) {
                break;
            }
            long excess = adjustedTotal - maxAllowed;
            long dec = scaled[best] > step ? Math.min(scaled[best] - step, Math.min(step, excess)) : Math.min(scaled[best], excess);
            if (dec <= 0) {
                dec = Math.min(scaled[best], excess);
            }
            scaled[best] -= dec;
            adjustedTotal -= dec;
        }
        while (adjustedTotal < minAllowed) {
            int best = -1;
            for (int k = 0; k < scaled.length; k++) {
                if (scaled[k] < orig[k] && (best < 0 || (orig[k] - scaled[k]) > (orig[best] - scaled[best]))) {
                    best = k;
                }
            }
            if (best < 0) {
                break;
            }
            long need = minAllowed - adjustedTotal;
            long inc = Math.min(orig[best] - scaled[best], Math.min(step, need));
            if (inc <= 0) {
                break;
            }
            scaled[best] += inc;
            adjustedTotal += inc;
        }

        List<ProposalChange> result = new ArrayList<>(changes);
        for (int k = 0; k < pricedIndices.size(); k++) {
            int idx = pricedIndices.get(k);
            ProposalChange.Add add = (ProposalChange.Add) changes.get(idx);
            result.set(idx, new ProposalChange.Add(add.dayNumber(), add.title(), add.activityType(), add.place(),
                    add.startTime(), add.endTime(), scaled[k], CostSource.AI, add.notes(), add.reason()));
        }
        log.info("Dieu chinh du toan chuyen ID={} tu {} xuong {} {} (ngan sach {} {})",
                trip.getId(), total, adjustedTotal, currency, budget, currency);
        return result;
    }

    private static final Set<String> CAFE_TAGS = Set.of(
            "cafe", "coffee_shop", "tea_house", "bubble_tea_store", "juice_shop", "bar", "pub", "wine_bar",
            "performing_arts_theater", "event_venue", "night_club", "entertainment"
    );

    private static final Set<String> RESTAURANT_TAGS = Set.of(
            "restaurant", "vietnamese_restaurant", "asian_restaurant", "seafood_restaurant",
            "chinese_restaurant", "japanese_restaurant", "korean_restaurant", "italian_restaurant",
            "french_restaurant", "fast_food_restaurant", "buffet_restaurant", "vegetarian_restaurant",
            "food_court", "diner", "meal_takeaway", "meal_delivery"
    );

    private static final Set<String> LODGING_TAGS = Set.of(
            "lodging", "hotel", "resort_hotel", "motel", "guest_house", "bed_and_breakfast",
            "hostel", "campground", "inn"
    );

    private static final Set<String> ATTRACTION_TAGS = Set.of(
            "tourist_attraction", "historical_landmark", "museum", "park", "national_park",
            "amusement_park", "place_of_worship", "church", "hindu_temple", "zoo", "aquarium",
            "art_gallery", "scenic_spot", "natural_feature"
    );

    private static boolean hasTag(PlaceResponse p, Set<String> tags) {
        if (p == null) return false;
        if (p.getPrimaryType() != null && tags.contains(p.getPrimaryType().toLowerCase(Locale.ROOT))) return true;
        if (p.getCategory() != null && tags.contains(p.getCategory().toLowerCase(Locale.ROOT))) return true;
        if (p.getTypes() != null) {
            for (String t : p.getTypes()) {
                if (tags.contains(t.toLowerCase(Locale.ROOT))) return true;
            }
        }
        return false;
    }

    private static boolean isCafeOrDrinkPlace(PlaceResponse p) {
        return hasTag(p, CAFE_TAGS);
    }

    private static boolean isRestaurantPlace(PlaceResponse p) {
        if (p == null) return false;
        if (hasTag(p, RESTAURANT_TAGS)) return true;
        if (p.getPrimaryType() != null && p.getPrimaryType().toLowerCase(Locale.ROOT).endsWith("_restaurant")) return true;
        if (p.getCategory() != null && p.getCategory().toLowerCase(Locale.ROOT).endsWith("_restaurant")) return true;
        if (p.getTypes() != null) {
            for (String t : p.getTypes()) {
                if (t.toLowerCase(Locale.ROOT).endsWith("_restaurant")) return true;
            }
        }
        return false;
    }

    private static boolean isLodgingPlace(PlaceResponse p) {
        return hasTag(p, LODGING_TAGS);
    }

    private static boolean isAttractionPlace(PlaceResponse p) {
        return hasTag(p, ATTRACTION_TAGS);
    }

    private static boolean isDrinkActivity(String title, String notes) {
        String text = ((title != null ? title : "") + " " + (notes != null ? notes : "")).toLowerCase(Locale.ROOT);
        return text.contains("cà phê") || text.contains("cafe") || text.contains("coffee")
                || text.contains("uống nước") || text.contains("quán nước") || text.contains("trà")
                || text.contains("đồ uống") || text.contains("chill") || text.contains("ngắm hoàng hôn")
                || text.contains("ngắm mây") || text.contains("ngắm cảnh") || text.contains("bar")
                || text.contains("pub") || text.contains("show") || text.contains("nhạc")
                || text.contains("ca nhạc") || text.contains("âm nhạc") || text.contains("hát")
                || text.contains("lala");
    }

    static boolean isMainMealActivity(String title, String notes, ActivityType type) {
        if (isDrinkActivity(title, notes)) {
            return false;
        }
        if (type == ActivityType.FOOD) {
            return true;
        }
        String text = ((title != null ? title : "") + " " + (notes != null ? notes : "")).toLowerCase(Locale.ROOT);
        return text.contains("ăn trưa") || text.contains("ăn tối") || text.contains("ăn sáng")
                || text.contains("bữa trưa") || text.contains("bữa tối") || text.contains("bữa sáng")
                || text.contains("cơm") || text.contains("lẩu") || text.contains("đặc sản")
                || text.contains("hải sản") || text.contains("nhà hàng") || text.contains("quán ăn")
                || text.contains("ẩm thực");
    }

    private static boolean isLodgingActivity(String title, String notes, ActivityType type) {
        if (type == ActivityType.ACCOMMODATION) {
            return true;
        }
        String text = ((title != null ? title : "") + " " + (notes != null ? notes : "")).toLowerCase(Locale.ROOT);
        return text.contains("khách sạn") || text.contains("hotel") || text.contains("resort")
                || text.contains("homestay") || text.contains("nghỉ đêm") || text.contains("nhận phòng")
                || text.contains("check-in khách sạn") || text.contains("lưu trú");
    }

    private static boolean isTagCompatible(PlaceResponse p, boolean isMeal, boolean isDrink, boolean isLodging, ActivityType type) {
        if (isMeal) {
            // Main meal activity: Must NOT be purely a cafe/drink shop or hotel without restaurant!
            if (isCafeOrDrinkPlace(p) && !isRestaurantPlace(p)) {
                return false;
            }
            if (isLodgingPlace(p) && !isRestaurantPlace(p)) {
                return false;
            }
            return true;
        }
        if (isDrink) {
            if (isLodgingPlace(p) && !isCafeOrDrinkPlace(p)) {
                return false;
            }
            return true;
        }
        if (isLodging) {
            return isLodgingPlace(p);
        }
        if (type == ActivityType.SIGHTSEEING) {
            if (isLodgingPlace(p) && !isAttractionPlace(p)) {
                return false;
            }
            return true;
        }
        return true;
    }

    private static double scoreCandidate(PlaceResponse p, String placeName,
                                         boolean isMeal, boolean isDrink, boolean isLodging) {
        double score = 0.0;
        if (placeName != null && !placeName.isBlank()) {
            score += nameMatch(placeName, p.getName()) * 50.0;
        } else {
            score += 20.0;
        }
        if (isMeal && isRestaurantPlace(p)) {
            score += 40.0;
        }
        if (isDrink && isCafeOrDrinkPlace(p)) {
            score += 40.0;
        }
        if (isLodging && isLodgingPlace(p)) {
            score += 40.0;
        }
        if (isAttractionPlace(p)) {
            score += 10.0;
        }
        if (p.getRating() != null) {
            score += p.getRating().doubleValue() * 2.0;
            if (p.getUserRatingsTotal() != null && p.getUserRatingsTotal() > 0) {
                score += Math.min(5.0, Math.log10(p.getUserRatingsTotal()));
            }
        }
        return score;
    }

    private Optional<PlaceResponse> pickBestMatch(List<PlaceResponse> candidates, String placeName,
                                                  boolean isMeal, boolean isDrink, boolean isLodging,
                                                  ActivityType type, Set<String> disliked, Set<String> used) {
        return candidates.stream()
                .filter(p -> p.getExternalId() != null && !disliked.contains(p.getExternalId()) && !used.contains(p.getExternalId()))
                .filter(p -> isTagCompatible(p, isMeal, isDrink, isLodging, type))
                .filter(p -> placeName == null || placeName.isBlank() || nameMatch(placeName, p.getName()) >= MIN_NAME_MATCH)
                .max(java.util.Comparator.comparingDouble(p -> scoreCandidate(p, placeName, isMeal, isDrink, isLodging)));
    }

    /** Tìm địa điểm thật cho một ý tưởng và ghi lượt tìm vào nhật ký công cụ (BR-505). */
    private Optional<PlaceResponse> findReal(TripEntity trip, String query, String placeName,
                                             ActivityType activityType, String title, String notes,
                                             Set<String> disliked, Set<String> used,
                                             String conversationId, List<String> executionIds) {
        boolean isDrink = isDrinkActivity(title, notes);
        boolean isMeal = isMainMealActivity(title, notes, activityType);
        boolean isLodging = isLodgingActivity(title, notes, activityType);

        String effective = PlaceTools.withDietaryKeywords(query, trip.getGroupProfile());
        long started = System.nanoTime();
        List<PlaceResponse> results;
        ToolExecutionStatus status = ToolExecutionStatus.OK;
        String error = null;
        try {
            results = placeService.searchPlaces(effective, destinationName(trip));
        } catch (RuntimeException e) {
            results = List.of();
            status = ToolExecutionStatus.ERROR;
            error = e.getMessage();
        }

        Optional<PlaceResponse> match = pickBestMatch(results, placeName, isMeal, isDrink, isLodging, activityType, disliked, used);

        // Fallback by tag if initial query didn't return any compatible place for this category
        if (match.isEmpty()) {
            if (isMeal) {
                try {
                    List<PlaceResponse> mealFallbacks = placeService.searchPlaces("nhà hàng " + destinationName(trip), destinationName(trip));
                    match = pickBestMatch(mealFallbacks, null, true, false, false, activityType, disliked, used);
                } catch (Exception ignored) {
                }
            } else if (isDrink) {
                try {
                    List<PlaceResponse> drinkFallbacks = placeService.searchPlaces("quán cà phê " + destinationName(trip), destinationName(trip));
                    match = pickBestMatch(drinkFallbacks, null, false, true, false, activityType, disliked, used);
                } catch (Exception ignored) {
                }
            } else if (isLodging) {
                try {
                    List<PlaceResponse> lodgingFallbacks = placeService.searchPlaces("khách sạn " + destinationName(trip), destinationName(trip));
                    match = pickBestMatch(lodgingFallbacks, null, false, false, true, activityType, disliked, used);
                } catch (Exception ignored) {
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("candidates", results.stream().limit(properties.maxSearchResults()).map(PlaceResponse::getName).toList());
        result.put("picked", match.map(PlaceResponse::getName).orElse(null));
        AiToolExecutionEntity saved = executionRepository.save(AiToolExecutionEntity.builder()
                .conversationId(conversationId)
                .tripId(trip.getId())
                .userId(trip.getUser().getId())
                .toolName("search_places")
                .arguments(objectMapper.valueToTree(Map.of("query", effective, "placeName", String.valueOf(placeName))))
                .result(objectMapper.valueToTree(result))
                .status(status)
                .errorMessage(error)
                .executionTimeMs((int) ((System.nanoTime() - started) / 1_000_000))
                .build());
        executionIds.add(saved.getId());
        return match;
    }

    /** Tỉ lệ số từ của tên mô hình đưa ra có mặt trong tên địa điểm thật (bỏ dấu, không phân biệt hoa thường). */
    static double nameMatch(String expected, String actual) {
        Set<String> want = tokens(expected);
        if (want.isEmpty()) {
            return 0;
        }
        Set<String> have = tokens(actual);
        long hit = want.stream().filter(have::contains).count();
        return hit / (double) want.size();
    }

    private static Set<String> tokens(String text) {
        if (text == null) {
            return Set.of();
        }
        String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return Arrays.stream(plain.split("[^a-z0-9]+")).filter(t -> t.length() >= 2).collect(Collectors.toSet());
    }

    private static ActivityType parseType(String value) {
        try {
            return value == null ? ActivityType.OTHER : ActivityType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ActivityType.OTHER;
        }
    }

    private static LocalTime parseTime(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalTime.parse(value.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a.strip();
        }
        return b != null && !b.isBlank() ? b.strip() : null;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
