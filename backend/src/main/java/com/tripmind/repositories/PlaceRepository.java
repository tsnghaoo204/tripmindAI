package com.tripmind.repositories;

import com.tripmind.entities.PlaceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlaceRepository extends JpaRepository<PlaceEntity, String> {

    Optional<PlaceEntity> findByProviderAndExternalId(String provider, String externalId);

    Optional<PlaceEntity> findFirstByExternalId(String externalId);

    List<PlaceEntity> findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCaseOrAddressContainingIgnoreCase(
            String name, String category, String address);

    List<PlaceEntity> findTop20ByOrderByIdDesc();
}
