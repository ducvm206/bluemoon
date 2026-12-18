package com.ducvm.backend.service;

import com.ducvm.backend.entity.MaintenanceRequest;
import com.ducvm.backend.dto.response.MaintenanceResponse;
import com.ducvm.backend.dto.request.MaintenanceRequests;
import com.ducvm.backend.enums.MaintenanceStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MaintenanceService {
    MaintenanceResponse submitRequest(MaintenanceRequest request);

    Optional<MaintenanceResponse> findRequest(UUID requestId);

    Page<MaintenanceResponse> findRequests(
        UUID apartmentId,
        MaintenanceStatus status,
        Pageable pageable
    );

    Page<MaintenanceResponse> findRequests(
        MaintenanceRequests.Search search,
        UUID managerUserId,
        UUID residentUserId,
        Pageable pageable
    );

    MaintenanceResponse updateRequest(UUID requestId, MaintenanceRequest changes);
}
