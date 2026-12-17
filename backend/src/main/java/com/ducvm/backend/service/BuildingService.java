package com.ducvm.backend.service;

import com.ducvm.backend.entity.Building;
import com.ducvm.backend.dto.response.BuildingResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BuildingService {
    BuildingResponse createBuilding(Building building);

    Optional<BuildingResponse> findBuilding(UUID buildingId);

    Page<BuildingResponse> findBuildings(Pageable pageable);

    Page<BuildingResponse> findBuildingsForManager(UUID managerId, Pageable pageable);

    BuildingResponse updateBuilding(UUID buildingId, Building changes);

    OperationResponse deleteBuilding(UUID buildingId);
}
