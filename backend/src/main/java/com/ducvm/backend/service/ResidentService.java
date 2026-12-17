package com.ducvm.backend.service;

import com.ducvm.backend.entity.ApartmentResident;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.dto.response.ResidentResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.enums.ResidentRelationship;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ResidentService {
    ResidentResponses.Resident createResident(Resident resident);

    Optional<ResidentResponses.Resident> findResident(UUID residentId);

    Optional<ResidentResponses.Resident> findResidentByUserId(UUID userId);

    Page<ResidentResponses.Resident> findResidents(Pageable pageable);

    Page<ResidentResponses.Resident> findResidentsForManager(UUID managerId, Pageable pageable);

    ResidentResponses.Resident updateResident(UUID residentId, Resident changes);

    OperationResponse deleteResident(UUID residentId);

    ResidentResponses.ApartmentLink linkResidentToApartment(
        UUID residentId,
        UUID apartmentId,
        ResidentRelationship relationship,
        boolean primary,
        LocalDate startDate
    );

    ResidentResponses.ApartmentLink endApartmentResidency(UUID apartmentResidentId, LocalDate endDate);
}
