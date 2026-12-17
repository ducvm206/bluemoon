package com.ducvm.backend.service;

import com.ducvm.backend.entity.Apartment;
import com.ducvm.backend.dto.response.ApartmentResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ApartmentService {
    ApartmentResponse createApartment(Apartment apartment);

    Optional<ApartmentResponse> findApartment(UUID apartmentId);

    Page<ApartmentResponse> findApartments(UUID buildingId, Pageable pageable);

    Page<ApartmentResponse> findApartmentsForManager(UUID managerId, UUID buildingId, Pageable pageable);

    ApartmentResponse updateApartment(UUID apartmentId, Apartment changes);

    OperationResponse deleteApartment(UUID apartmentId);
}
