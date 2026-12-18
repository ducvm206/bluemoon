package com.ducvm.backend.repository;

import com.ducvm.backend.entity.MaintenanceRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, UUID> {
    @Query("""
        select request from MaintenanceRequest request
        where (:apartmentId is null or request.apartment.id = :apartmentId)
          and (:buildingId is null or request.apartment.building.id = :buildingId)
          and (:status is null or request.status = :status)
          and (:managerId is null or request.apartment.building.manager.id = :managerId)
          and (:residentUserId is null or request.resident.user.id = :residentUserId)
        """)
    Page<MaintenanceRequest> searchRequests(
        @Param("apartmentId") UUID apartmentId,
        @Param("buildingId") UUID buildingId,
        @Param("status") String status,
        @Param("managerId") UUID managerId,
        @Param("residentUserId") UUID residentUserId,
        Pageable pageable
    );
    Page<MaintenanceRequest> findByApartment_Id(UUID apartmentId, Pageable pageable);

    Page<MaintenanceRequest> findByStatus(String status, Pageable pageable);

    Page<MaintenanceRequest> findByApartment_IdAndStatus(
        UUID apartmentId,
        String status,
        Pageable pageable
    );
}
