package com.ducvm.backend.repository;

import com.ducvm.backend.entity.ApartmentResident;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApartmentResidentRepository extends JpaRepository<ApartmentResident, UUID> {
    List<ApartmentResident> findByApartment_IdAndEndDateIsNull(UUID apartmentId);

    List<ApartmentResident> findByResident_IdAndEndDateIsNull(UUID residentId);

    List<ApartmentResident> findByResident_IdOrderByStartDateDesc(UUID residentId);

    boolean existsByApartment_IdAndResident_IdAndEndDateIsNull(UUID apartmentId, UUID residentId);

    boolean existsByApartment_IdAndResident_User_IdAndEndDateIsNull(UUID apartmentId, UUID userId);

    boolean existsByApartment_IdAndPrimaryTrueAndEndDateIsNull(UUID apartmentId);
}
