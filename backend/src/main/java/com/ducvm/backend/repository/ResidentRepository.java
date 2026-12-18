package com.ducvm.backend.repository;

import com.ducvm.backend.entity.Resident;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResidentRepository extends JpaRepository<Resident, UUID> {
    Optional<Resident> findByUser_Id(UUID userId);

    @Query(value = """
        select distinct resident from Resident resident
        where exists (select link.id from ApartmentResident link
            where link.resident = resident and link.endDate is null
              and link.apartment.building.manager.id = :managerId)
        """, countQuery = """
        select count(distinct resident) from Resident resident
        where exists (select link.id from ApartmentResident link
            where link.resident = resident and link.endDate is null
              and link.apartment.building.manager.id = :managerId)
        """)
    Page<Resident> findResidentsByManagerId(@Param("managerId") UUID managerId, Pageable pageable);

    @Query("""
        select count(distinct resident) from Resident resident
        where exists (
            select apartmentResident.id from ApartmentResident apartmentResident
            where apartmentResident.resident = resident
              and apartmentResident.endDate is null
              and apartmentResident.apartment.building.manager.id = :managerId
        )
        """)
    long countActiveResidentsByManagerId(@Param("managerId") UUID managerId);
}
