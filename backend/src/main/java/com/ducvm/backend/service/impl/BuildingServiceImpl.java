package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.BuildingResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.Building;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.BuildingRepository;
import com.ducvm.backend.service.BuildingService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BuildingServiceImpl implements BuildingService {
    private final BuildingRepository buildingRepository;

    @Override
    public BuildingResponse createBuilding(Building building) {
        return ServiceResponseMapper.toResponse(buildingRepository.save(building));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BuildingResponse> findBuilding(UUID buildingId) {
        return buildingRepository.findById(buildingId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BuildingResponse> findBuildings(Pageable pageable) {
        return buildingRepository.findAll(pageable).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BuildingResponse> findBuildingsForManager(UUID managerId, Pageable pageable) {
        return buildingRepository.findByManager_Id(managerId, pageable).map(ServiceResponseMapper::toResponse);
    }

    @Override
    public BuildingResponse updateBuilding(UUID buildingId, Building changes) {
        Building building = buildingRepository.findById(buildingId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Building was not found"));
        building.setName(changes.getName());
        building.setAddress(changes.getAddress());
        building.setDescription(changes.getDescription());
        building.setManager(changes.getManager());
        return ServiceResponseMapper.toResponse(buildingRepository.save(building));
    }

    @Override
    public OperationResponse deleteBuilding(UUID buildingId) {
        if (!buildingRepository.existsById(buildingId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Building was not found");
        }
        buildingRepository.deleteById(buildingId);
        return new OperationResponse(true, "Building deleted successfully");
    }
}
