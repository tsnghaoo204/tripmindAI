package com.tripmind.services;

import com.tripmind.domains.requests.UserPreferencesRequest;
import com.tripmind.domains.responses.UserPreferencesResponse;
import com.tripmind.entities.UserEntity;
import com.tripmind.exceptions.AppException;
import com.tripmind.exceptions.ErrorCode;
import com.tripmind.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Sở thích mặc định của tài khoản (FR-007), lưu trực tiếp trên {@code users}. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserPreferencesService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserPreferencesResponse get(String userId) {
        return userRepository.findById(userId)
                .map(this::toResponse)
                .orElseGet(() -> UserPreferencesResponse.builder().preferences(List.of()).build());
    }

    @Transactional
    public UserPreferencesResponse update(String userId, UserPreferencesRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found: " + userId));
        user.setTravelStyle(request.getTravelStyle());
        user.setBudgetPreference(request.getBudgetPreference());
        user.setPreferences(request.getPreferences() == null ? new ArrayList<>() : new ArrayList<>(request.getPreferences()
                .stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new))));
        UserEntity saved = userRepository.save(user);
        log.info("Updated default preferences for user ID={}", userId);
        return toResponse(saved);
    }

    private UserPreferencesResponse toResponse(UserEntity user) {
        return UserPreferencesResponse.builder()
                .travelStyle(user.getTravelStyle())
                .budgetPreference(user.getBudgetPreference())
                .preferences(user.getPreferences() == null ? List.of() : user.getPreferences())
                .build();
    }
}
