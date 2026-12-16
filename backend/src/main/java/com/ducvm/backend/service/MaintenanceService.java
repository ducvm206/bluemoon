package com.ducvm.backend.service;

import com.ducvm.backend.entity.MaintenanceRequest;
import com.ducvm.backend.enums.MaintenanceStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MaintenanceService {
    MaintenanceRequest submitRequest(MaintenanceRequest request);

    Optional<MaintenanceRequest> findRequest(UUID requestId);

    Page<MaintenanceRequest> findRequests(
        UUID apartmentId,
        MaintenanceStatus status,
        Pageable pageable
    );

    MaintenanceRequest updateRequest(UUID requestId, MaintenanceRequest changes);
}
