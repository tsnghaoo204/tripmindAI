package com.tripmind.services;

import com.tripmind.domains.responses.SavedPlaceResponse;
import com.tripmind.entities.PlaceEntity;
import com.tripmind.entities.UserPlaceEntity;
import com.tripmind.entities.UserEntity;
import com.tripmind.repositories.PlaceRepository;
import com.tripmind.repositories.UserPlaceRepository;
import com.tripmind.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavedPlaceServiceTest {

    @Mock
    private UserPlaceRepository userPlaceRepository;

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SavedPlaceServiceImpl savedPlaceService;

    private PlaceEntity place;

    @BeforeEach
    void setUp() {
        place = PlaceEntity.builder().id("PLACE0000010").name("Cầu Vàng Bà Nà").build();
    }

    @Test
    @DisplayName("Should save place successfully")
    void shouldSavePlace() {
        when(userRepository.existsById("USER0000001")).thenReturn(true);
        when(placeRepository.findById("PLACE0000010")).thenReturn(Optional.of(place));
        when(userPlaceRepository.findByUserIdAndPlaceId("USER0000001", "PLACE0000010")).thenReturn(Optional.empty());

        UserPlaceEntity savedEntity = UserPlaceEntity.builder()
                .id("UPLC0000100")
                .userId("USER0000001")
                .place(place)
                .saved(true)
                .savedAt(Instant.now())
                .build();
        when(userPlaceRepository.save(any(UserPlaceEntity.class))).thenReturn(savedEntity);

        SavedPlaceResponse response = savedPlaceService.savePlace("USER0000001", "PLACE0000010");

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("UPLC0000100");
        assertThat(response.getPlace().getName()).isEqualTo("Cầu Vàng Bà Nà");
        verify(userPlaceRepository).save(any(UserPlaceEntity.class));
    }

    @Test
    @DisplayName("Should unsave place successfully")
    void shouldUnsavePlace() {
        UserPlaceEntity savedOnly = UserPlaceEntity.builder()
                .id("UPLC0000100")
                .userId("USER0000001")
                .place(place)
                .saved(true)
                .build();
        when(userPlaceRepository.findByUserIdAndPlaceId("USER0000001", "PLACE0000010"))
                .thenReturn(Optional.of(savedOnly));
        savedPlaceService.unsavePlace("USER0000001", "PLACE0000010");
        verify(userPlaceRepository).delete(savedOnly);
    }

    @Test
    @DisplayName("Should retrieve saved places list")
    void shouldGetSavedPlaces() {
        UserPlaceEntity entity = UserPlaceEntity.builder()
                .id("UPLC0000100")
                .userId("USER0000001")
                .place(place)
                .saved(true)
                .savedAt(Instant.now())
                .build();

        when(userPlaceRepository.findByUserIdAndSavedTrueOrderBySavedAtDesc("USER0000001")).thenReturn(List.of(entity));

        List<SavedPlaceResponse> responses = savedPlaceService.getSavedPlaces("USER0000001");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getPlace().getName()).isEqualTo("Cầu Vàng Bà Nà");
    }
}
