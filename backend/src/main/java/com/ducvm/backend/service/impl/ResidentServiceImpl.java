package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.ResidentResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.ApartmentResident;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.ResidentRepository;
import com.ducvm.backend.service.ResidentService;
import com.ducvm.backend.enums.ResidentRelationship;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ResidentServiceImpl implements ResidentService {
    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;

    @Override
    public ResidentResponses.Resident createResident(Resident resident) {
        return map(residentRepository.save(resident));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResidentResponses.Resident> findResident(UUID residentId) {
        return residentRepository.findById(residentId).map(this::map);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResidentResponses.Resident> findResidentByUserId(UUID userId) {
        return residentRepository.findByUser_Id(userId).map(this::map);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResidentResponses.Resident> findResidents(Pageable pageable) {
        return residentRepository.findAll(pageable).map(this::map);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResidentResponses.Resident> findResidentsForManager(UUID managerId, Pageable pageable) {
        return residentRepository.findResidentsByManagerId(managerId, pageable).map(this::map);
    }

    @Override
    public ResidentResponses.Resident updateResident(UUID residentId, Resident changes) {
        Resident resident = residentRepository.findById(residentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident was not found"));
        resident.setUser(changes.getUser());
        resident.setFullName(changes.getFullName());
        resident.setPhone(changes.getPhone());
        resident.setEmail(changes.getEmail());
        resident.setIdentityNumber(changes.getIdentityNumber());
        resident.setDateOfBirth(changes.getDateOfBirth());
        resident.setEmergencyContactName(changes.getEmergencyContactName());
        resident.setEmergencyContactPhone(changes.getEmergencyContactPhone());
        return map(residentRepository.save(resident));
    }

    @Override
    public OperationResponse deleteResident(UUID residentId) {
        if (!residentRepository.existsById(residentId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resident was not found");
        }
        if (!apartmentResidentRepository.findByResident_IdAndEndDateIsNull(residentId).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "End the resident's active apartment link before deletion");
        }
        residentRepository.deleteById(residentId);
        return new OperationResponse(true, "Resident deleted successfully");
    }

    @Override
    public ResidentResponses.ApartmentLink linkResidentToApartment(
        UUID residentId,
        UUID apartmentId,
        ResidentRelationship relationship,
        boolean primary,
        LocalDate startDate
    ) {
        Resident resident = residentRepository.findById(residentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident was not found"));
        var apartment = apartmentRepository.findById(apartmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
        if (apartmentResidentRepository.existsByApartment_IdAndResident_IdAndEndDateIsNull(apartmentId, residentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Resident is already linked to this apartment");
        }
        if (!apartmentResidentRepository.findByResident_IdAndEndDateIsNull(residentId).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Resident already has an active apartment link");
        }
        if (primary && apartmentResidentRepository.existsByApartment_IdAndPrimaryTrueAndEndDateIsNull(apartmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Apartment already has an active primary resident");
        }
        ApartmentResident link = new ApartmentResident();
        link.setResident(resident);
        link.setApartment(apartment);
        link.setRelationship(relationship.getValue());
        link.setPrimary(primary);
        if (startDate == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Residency start date is required");
        }
        link.setStartDate(startDate);
        return ServiceResponseMapper.toResponse(apartmentResidentRepository.save(link));
    }

    @Override
    public ResidentResponses.ApartmentLink endApartmentResidency(UUID apartmentResidentId, LocalDate endDate) {
        ApartmentResident link = apartmentResidentRepository.findById(apartmentResidentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment residency was not found"));
        if (endDate == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Residency end date is required");
        }
        if (endDate.isBefore(link.getStartDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        }
        if (link.getEndDate() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "Residency has already ended");
        }
        link.setEndDate(endDate);
        return ServiceResponseMapper.toResponse(apartmentResidentRepository.save(link));
    }

    private ResidentResponses.Resident map(Resident resident) {
        List<ApartmentResident> links = apartmentResidentRepository.findByResident_IdOrderByStartDateDesc(resident.getId());
        return ServiceResponseMapper.toResponse(resident, links);
    }
}
