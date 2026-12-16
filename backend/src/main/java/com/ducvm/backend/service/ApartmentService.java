package com.ducvm.backend.service;

import com.ducvm.backend.entity.Apartment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ApartmentService {
    Apartment createApartment(Apartment apartment);

    Optional<Apartment> findApartment(UUID apartmentId);

    Page<Apartment> findApartments(UUID buildingId, Pageable pageable);

    Apartment updateApartment(UUID apartmentId, Apartment changes);

    void deleteApartment(UUID apartmentId);
}
