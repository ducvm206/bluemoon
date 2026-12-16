package com.ducvm.backend.service;

import com.ducvm.backend.entity.Building;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BuildingService {
    Building createBuilding(Building building);

    Optional<Building> findBuilding(UUID buildingId);

    Page<Building> findBuildings(Pageable pageable);

    Building updateBuilding(UUID buildingId, Building changes);

    void deleteBuilding(UUID buildingId);
}
