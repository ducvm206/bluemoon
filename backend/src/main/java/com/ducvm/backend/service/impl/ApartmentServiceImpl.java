package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.ApartmentResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.Apartment;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.service.ApartmentService;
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
public class ApartmentServiceImpl implements ApartmentService {
    private final ApartmentRepository apartmentRepository;

    @Override
    public ApartmentResponse createApartment(Apartment apartment) {
        if (apartmentRepository.existsByBuilding_IdAndApartmentNumber(
            apartment.getBuilding().getId(), apartment.getApartmentNumber())) {
            throw new ApiException(HttpStatus.CONFLICT, "An apartment with this number already exists in the building");
        }
        return ServiceResponseMapper.toResponse(apartmentRepository.save(apartment));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ApartmentResponse> findApartment(UUID apartmentId) {
        return apartmentRepository.findById(apartmentId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApartmentResponse> findApartments(UUID buildingId, Pageable pageable) {
        Page<Apartment> result = buildingId == null
            ? apartmentRepository.findAll(pageable)
            : apartmentRepository.findByBuilding_Id(buildingId, pageable);
        return result.map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApartmentResponse> findApartmentsForManager(UUID managerId, UUID buildingId, Pageable pageable) {
        Page<Apartment> result = buildingId == null
            ? apartmentRepository.findByBuilding_Manager_Id(managerId, pageable)
            : apartmentRepository.findByBuilding_Manager_IdAndBuilding_Id(managerId, buildingId, pageable);
        return result.map(ServiceResponseMapper::toResponse);
    }

    @Override
    public ApartmentResponse updateApartment(UUID apartmentId, Apartment changes) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
        if (apartmentRepository.existsByBuilding_IdAndApartmentNumberAndIdNot(
            changes.getBuilding().getId(), changes.getApartmentNumber(), apartmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "An apartment with this number already exists in the building");
        }
        apartment.setBuilding(changes.getBuilding());
        apartment.setApartmentNumber(changes.getApartmentNumber());
        apartment.setFloorNumber(changes.getFloorNumber());
        apartment.setAreaSqm(changes.getAreaSqm());
        apartment.setStatus(changes.getStatus());
        apartment.setDescription(changes.getDescription());
        return ServiceResponseMapper.toResponse(apartmentRepository.save(apartment));
    }

    @Override
    public OperationResponse deleteApartment(UUID apartmentId) {
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found");
        }
        apartmentRepository.deleteById(apartmentId);
        return new OperationResponse(true, "Apartment deleted successfully");
    }
}
