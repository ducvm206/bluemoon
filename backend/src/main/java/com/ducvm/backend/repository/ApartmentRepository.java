package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Apartment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApartmentRepository extends JpaRepository<Apartment, UUID> {
    Page<Apartment> findByBuilding_Id(UUID buildingId, Pageable pageable);

    List<Apartment> findByBuilding_Id(UUID buildingId);

    long countByBuilding_Manager_Id(UUID managerId);

    long countByBuilding_Manager_IdAndStatus(UUID managerId, String status);

    boolean existsByBuilding_IdAndApartmentNumber(UUID buildingId, String apartmentNumber);
}
