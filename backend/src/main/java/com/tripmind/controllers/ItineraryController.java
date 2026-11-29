package com.tripmind.controllers;

import com.tripmind.domains.requests.CreateActivityRequest;
import com.tripmind.domains.requests.ReorderActivitiesRequest;
import com.tripmind.domains.requests.UpdateActivityRequest;
import com.tripmind.domains.responses.*;
import com.tripmind.enums.ActivityType;
import com.tripmind.services.ActivityAlternativeService;
import com.tripmind.services.ItineraryService;
import com.tripmind.configurations.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Itinerary & Activities", description = "APIs for trip itineraries, activities, distance calculations and reordering")
public class ItineraryController {

    private final ItineraryService itineraryService;
    private final ActivityAlternativeService alternativeService;

    @GetMapping("/api/trips/{tripId}/itinerary")
    @Operation(summary = "Get full trip itinerary with calculated distances and ideal timing tips")
    public ResponseEntity<ApiResponse<ItineraryResponse>> getTripItinerary(@PathVariable String tripId) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ItineraryResponse response = itineraryService.getItinerary(currentUserId, tripId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/api/trips/{tripId}/itinerary/activities")
    @Operation(summary = "Add an activity to a specific day in the trip itinerary")
    public ResponseEntity<ApiResponse<ActivityResponse>> addActivity(
            @PathVariable String tripId,
            @Valid @RequestBody CreateActivityRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ActivityResponse response = itineraryService.addActivity(currentUserId, tripId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Activity added successfully", response));
    }

    @PutMapping("/api/activities/{activityId}")
    @Operation(summary = "Update activity details (notes, cost, timing, status)")
    public ResponseEntity<ApiResponse<ActivityResponse>> updateActivity(
            @PathVariable String activityId,
            @Valid @RequestBody UpdateActivityRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ActivityResponse response = itineraryService.updateActivity(currentUserId, activityId, request);
        return ResponseEntity.ok(ApiResponse.ok("Activity updated successfully", response));
    }

    @DeleteMapping("/api/activities/{activityId}")
    @Operation(summary = "Delete an activity and re-index remaining activities")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(@PathVariable String activityId) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        itineraryService.deleteActivity(currentUserId, activityId);
        return ResponseEntity.ok(ApiResponse.ok("Activity deleted successfully", null));
    }

    @GetMapping("/api/trips/{tripId}/cost-estimate")
    @Operation(summary = "Suggest estimated cost from Google price level × travelers (null when there is no price data)")
    public ResponseEntity<ApiResponse<CostEstimateResponse>> estimateCost(
            @PathVariable String tripId,
            @RequestParam(required = false) String placeId,
            @RequestParam(required = false) Integer priceLevel,
            @RequestParam(required = false) ActivityType activityType) {
        CostEstimateResponse response = itineraryService.estimateCost(
                SecurityUtils.getCurrentUserId(), tripId, placeId, priceLevel, activityType);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/api/itinerary-days/{dayId}/reorder")
    @Operation(summary = "Reorder activities for a day (drag & drop) and recalculate distances")
    public ResponseEntity<ApiResponse<ItineraryDayResponse>> reorderActivities(
            @PathVariable String dayId,
            @Valid @RequestBody ReorderActivitiesRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ItineraryDayResponse response = itineraryService.reorderActivities(currentUserId, dayId, request.getActivityIds());
        return ResponseEntity.ok(ApiResponse.ok("Activities reordered successfully", response));
    }

    @GetMapping("/api/activities/{activityId}/alternatives")
    @Operation(summary = "Get or generate top 3 budget/tier alternatives for a food or lodging activity")
    public ResponseEntity<ApiResponse<List<ActivityAlternativeResponse>>> getAlternatives(@PathVariable String activityId) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        List<ActivityAlternativeResponse> response = alternativeService.getOrGenerateAlternatives(currentUserId, activityId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/api/activities/{activityId}/alternatives/{altId}/select")
    @Operation(summary = "Select an alternative for an activity, updating its place, title and cost")
    public ResponseEntity<ApiResponse<ActivityResponse>> selectAlternative(
            @PathVariable String activityId,
            @PathVariable String altId) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        ActivityResponse response = alternativeService.selectAlternative(currentUserId, activityId, altId);
        return ResponseEntity.ok(ApiResponse.ok("Alternative selected successfully", response));
    }
}
