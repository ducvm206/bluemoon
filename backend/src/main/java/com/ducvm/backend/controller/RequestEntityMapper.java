package com.ducvm.backend.controller;

import com.ducvm.backend.enums.RoleName;

import com.ducvm.backend.enums.MaintenanceStatus;


import com.ducvm.backend.dto.request.ApartmentRequests;
import com.ducvm.backend.dto.request.BuildingRequests;
import com.ducvm.backend.dto.request.FeeRequests;
import com.ducvm.backend.dto.request.MaintenanceRequests;
import com.ducvm.backend.dto.request.ResidentRequests;
import com.ducvm.backend.dto.request.UtilityReadingRequests;
import com.ducvm.backend.entity.Apartment;
import com.ducvm.backend.entity.Building;
import com.ducvm.backend.entity.FeeCategory;
import com.ducvm.backend.entity.FeeRate;
import com.ducvm.backend.entity.MaintenanceRequest;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.entity.UtilityReading;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.BuildingRepository;
import com.ducvm.backend.repository.FeeCategoryRepository;
import com.ducvm.backend.repository.ResidentRepository;
import com.ducvm.backend.repository.UserRepository;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RequestEntityMapper {
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeCategoryRepository feeCategoryRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;

    public Building toBuilding(BuildingRequests.Upsert request) {
        Building building = new Building();
        building.setName(request.name());
        building.setAddress(request.address());
        building.setDescription(request.description());
        if (request.managerId() != null) {
            var manager = userRepository.findById(request.managerId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Manager account was not found"));
            if (!RoleName.MANAGER.getValue().equals(manager.getRole().getName())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Assigned account must have the MANAGER role");
            }
            building.setManager(manager);
        }
        return building;
    }

    public Apartment toApartment(ApartmentRequests.Upsert request) {
        Apartment apartment = new Apartment();
        apartment.setBuilding(buildingRepository.findById(request.buildingId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Building was not found")));
        apartment.setApartmentNumber(request.apartmentNumber());
        apartment.setFloorNumber(request.floorNumber());
        apartment.setAreaSqm(request.areaSqm());
        apartment.setStatus(request.status().getValue());
        apartment.setDescription(request.description());
        return apartment;
    }

    public Resident toResident(ResidentRequests.Upsert request) {
        Resident resident = new Resident();
        if (request.userId() != null) {
            var user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
            if (!RoleName.RESIDENT.getValue().equals(user.getRole().getName())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Resident profile must be linked to a RESIDENT account");
            }
            resident.setUser(user);
        }
        resident.setFullName(request.fullName());
        resident.setPhone(request.phone());
        resident.setEmail(request.email());
        resident.setIdentityNumber(request.identityNumber());
        resident.setDateOfBirth(request.dateOfBirth());
        resident.setEmergencyContactName(request.emergencyContactName());
        resident.setEmergencyContactPhone(request.emergencyContactPhone());
        return resident;
    }

    public FeeCategory toFeeCategory(FeeRequests.CategoryUpsert request) {
        FeeCategory category = new FeeCategory();
        category.setName(request.name());
        category.setDescription(request.description());
        category.setCalculationMethod(request.calculationMethod().getValue());
        category.setUnit(request.unit());
        category.setActive(request.active() == null || request.active());
        return category;
    }

    public FeeRate toFeeRate(FeeRequests.RateCreate request) {
        FeeRate rate = new FeeRate();
        rate.setUnitPrice(request.unitPrice());
        rate.setEffectiveFrom(request.effectiveFrom());
        rate.setEffectiveTo(request.effectiveTo());
        return rate;
    }

    public UtilityReading toUtilityReading(UtilityReadingRequests.Upsert request, UUID userId) {
        UtilityReading reading = new UtilityReading();
        reading.setApartment(apartmentRepository.findById(request.apartmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found")));
        reading.setFeeCategory(feeCategoryRepository.findById(request.feeCategoryId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category was not found")));
        reading.setBillingPeriod(request.billingPeriod());
        reading.setPreviousReading(request.previousReading());
        reading.setCurrentReading(request.currentReading());
        reading.setRecordedBy(userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated account was not found")));
        reading.setNotes(request.notes());
        return reading;
    }

    public MaintenanceRequest toMaintenanceRequest(MaintenanceRequests.Create request, UUID userId) {
        MaintenanceRequest maintenance = new MaintenanceRequest();
        maintenance.setApartment(apartmentRepository.findById(request.apartmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found")));
        maintenance.setResident(residentRepository.findByUser_Id(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Resident profile was not found")));
        maintenance.setTitle(request.title());
        maintenance.setDescription(request.description());
        maintenance.setCategory(request.category());
        maintenance.setPriority(request.priority().getValue());
        maintenance.setStatus(MaintenanceStatus.SUBMITTED.getValue());
        maintenance.setSubmittedAt(OffsetDateTime.now());
        return maintenance;
    }

    public MaintenanceRequest toMaintenanceUpdate(MaintenanceRequests.Update request) {
        MaintenanceRequest maintenance = new MaintenanceRequest();
        maintenance.setStatus(request.status().getValue());
        maintenance.setAssignedTo(request.assignedTo() == null ? null : userRepository.findById(request.assignedTo())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assigned user was not found")));
        maintenance.setResolutionNotes(request.resolutionNotes());
        return maintenance;
    }

    public Building requireBuilding(UUID id) {
        return buildingRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Building was not found"));
    }

    public Apartment requireApartment(UUID id) {
        return apartmentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
    }
}
