package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.MaintenanceResponse;
import com.ducvm.backend.dto.request.MaintenanceRequests;
import com.ducvm.backend.entity.MaintenanceRequest;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.MaintenanceRequestRepository;
import com.ducvm.backend.service.MaintenanceService;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ducvm.backend.enums.MaintenanceStatus;

@Service
@RequiredArgsConstructor
@Transactional
public class MaintenanceServiceImpl implements MaintenanceService {
    private final MaintenanceRequestRepository maintenanceRequestRepository;

    @Override
    public MaintenanceResponse submitRequest(MaintenanceRequest request) {
        request.setStatus(MaintenanceStatus.SUBMITTED.getValue());
        if (request.getSubmittedAt() == null) {
            request.setSubmittedAt(OffsetDateTime.now());
        }
        return ServiceResponseMapper.toResponse(maintenanceRequestRepository.save(request));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MaintenanceResponse> findRequest(UUID requestId) {
        return maintenanceRequestRepository.findById(requestId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaintenanceResponse> findRequests(UUID apartmentId, MaintenanceStatus status, Pageable pageable) {
        Page<MaintenanceRequest> result;
        if (apartmentId != null && status != null) {
            result = maintenanceRequestRepository.findByApartment_IdAndStatus(
                apartmentId, status.getValue(), pageable);
        } else if (apartmentId != null) {
            result = maintenanceRequestRepository.findByApartment_Id(apartmentId, pageable);
        } else if (status != null) {
            result = maintenanceRequestRepository.findByStatus(status.getValue(), pageable);
        } else {
            result = maintenanceRequestRepository.findAll(pageable);
        }
        return result.map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaintenanceResponse> findRequests(
        MaintenanceRequests.Search search,
        UUID managerUserId,
        UUID residentUserId,
        Pageable pageable
    ) {
        return maintenanceRequestRepository.searchRequests(
            search.apartmentId(), search.buildingId(), search.status() == null ? null : search.status().getValue(),
            managerUserId, residentUserId, pageable
        ).map(ServiceResponseMapper::toResponse);
    }

    @Override
    public MaintenanceResponse updateRequest(UUID requestId, MaintenanceRequest changes) {
        MaintenanceRequest request = maintenanceRequestRepository.findById(requestId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Maintenance request was not found"));
        request.setStatus(changes.getStatus());
        request.setAssignedTo(changes.getAssignedTo());
        request.setResolutionNotes(changes.getResolutionNotes());
        if (MaintenanceStatus.RESOLVED.getValue().equals(changes.getStatus())) {
            request.setResolvedAt(OffsetDateTime.now());
        } else {
            request.setResolvedAt(null);
        }
        return ServiceResponseMapper.toResponse(maintenanceRequestRepository.save(request));
    }
}
