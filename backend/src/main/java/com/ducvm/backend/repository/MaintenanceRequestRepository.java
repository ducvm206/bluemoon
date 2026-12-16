package com.ducvm.backend.repository;

import com.ducvm.backend.entity.MaintenanceRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, UUID> {
    Page<MaintenanceRequest> findByApartment_Id(UUID apartmentId, Pageable pageable);

    Page<MaintenanceRequest> findByStatus(String status, Pageable pageable);

    Page<MaintenanceRequest> findByApartment_IdAndStatus(
        UUID apartmentId,
        String status,
        Pageable pageable
    );
}
