package com.ducvm.backend.service;

import com.ducvm.backend.entity.ApartmentResident;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.enums.ResidentRelationship;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ResidentService {
    Resident createResident(Resident resident);

    Optional<Resident> findResident(UUID residentId);

    Optional<Resident> findResidentByUserId(UUID userId);

    Page<Resident> findResidents(Pageable pageable);

    Resident updateResident(UUID residentId, Resident changes);

    void deleteResident(UUID residentId);

    ApartmentResident linkResidentToApartment(
        UUID residentId,
        UUID apartmentId,
        ResidentRelationship relationship,
        boolean primary,
        LocalDate startDate
    );

    ApartmentResident endApartmentResidency(UUID apartmentResidentId, LocalDate endDate);
}
