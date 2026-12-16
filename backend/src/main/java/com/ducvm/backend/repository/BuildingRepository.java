package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Building;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildingRepository extends JpaRepository<Building, UUID> {
    Page<Building> findByManager_Id(UUID managerId, Pageable pageable);

    List<Building> findByManager_Id(UUID managerId);
}
