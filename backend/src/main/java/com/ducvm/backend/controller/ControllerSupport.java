package com.ducvm.backend.controller;

import com.ducvm.backend.entity.User;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.repository.ApartmentRepository;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.BuildingRepository;
import com.ducvm.backend.repository.ResidentRepository;
import com.ducvm.backend.repository.InvoiceRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ControllerSupport {
    private final UserRepository userRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final ResidentRepository residentRepository;
    private final InvoiceRepository invoiceRepository;

    public User currentUser(Jwt jwt) {
        return userRepository.findByEmail(jwt.getSubject())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated account was not found"));
    }

    public UUID currentUserId(Jwt jwt) {
        return currentUser(jwt).getId();
    }

    public Pageable pageable(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be nonnegative and size must be between 1 and 100");
        }
        return PageRequest.of(page, size);
    }

    public void requireBuildingAccess(UUID buildingId, Jwt jwt) {
        var actor = currentUser(jwt);
        if ("ADMIN".equals(actor.getRole().getName())) return;
        var building = buildingRepository.findById(buildingId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Building was not found"));
        if (!"MANAGER".equals(actor.getRole().getName()) || building.getManager() == null
            || !building.getManager().getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Building is outside the account's access scope");
        }
    }

    public void requireApartmentAccess(UUID apartmentId, Jwt jwt) {
        var actor = currentUser(jwt);
        var apartment = apartmentRepository.findById(apartmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment was not found"));
        if ("ADMIN".equals(actor.getRole().getName())) return;
        if ("MANAGER".equals(actor.getRole().getName())) {
            requireBuildingAccess(apartment.getBuilding().getId(), jwt);
            return;
        }
        if (!"RESIDENT".equals(actor.getRole().getName())
            || !apartmentResidentRepository.existsByApartment_IdAndResident_User_IdAndEndDateIsNull(
                apartmentId, actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Apartment is outside the account's access scope");
        }
    }

    public void requireResidentAccess(UUID residentId, Jwt jwt) {
        var actor = currentUser(jwt);
        if ("ADMIN".equals(actor.getRole().getName())) return;
        var resident = residentRepository.findById(residentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident was not found"));
        if ("RESIDENT".equals(actor.getRole().getName()) && resident.getUser() != null
            && resident.getUser().getId().equals(actor.getId())) return;
        if ("MANAGER".equals(actor.getRole().getName())) {
            boolean scoped = apartmentResidentRepository.findByResident_IdAndEndDateIsNull(residentId).stream()
                .anyMatch(link -> link.getApartment().getBuilding().getManager() != null
                    && link.getApartment().getBuilding().getManager().getId().equals(actor.getId()));
            if (scoped) return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Resident is outside the account's access scope");
    }

    public void requireInvoiceAccess(UUID invoiceId, Jwt jwt) {
        var actor = currentUser(jwt);
        var invoice = invoiceRepository.findById(invoiceId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        if ("ADMIN".equals(actor.getRole().getName())) return;
        if ("MANAGER".equals(actor.getRole().getName())) {
            requireBuildingAccess(invoice.getApartment().getBuilding().getId(), jwt);
            return;
        }
        if (!"RESIDENT".equals(actor.getRole().getName())
            || !apartmentResidentRepository.existsByApartment_IdAndResident_User_IdAndEndDateIsNull(
                invoice.getApartment().getId(), actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invoice is outside the account's access scope");
        }
    }

    public void requireResidentUserAccess(UUID residentUserId, Jwt jwt) {
        var resident = residentRepository.findByUser_Id(residentUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resident profile was not found"));
        requireResidentAccess(resident.getId(), jwt);
    }

    public void requireCanDeleteUser(UUID targetUserId, Jwt jwt) {
        var actor = currentUser(jwt);
        if ("ADMIN".equals(actor.getRole().getName())) return;
        var target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        if (!"MANAGER".equals(actor.getRole().getName()) || !"RESIDENT".equals(target.getRole().getName())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Manager is not allowed to delete this account");
        }
        var resident = residentRepository.findByUser_Id(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Resident is not linked to the manager's buildings"));
        boolean scoped = apartmentResidentRepository.findByResident_IdAndEndDateIsNull(resident.getId()).stream()
            .anyMatch(link -> link.getApartment().getBuilding().getManager() != null
                && link.getApartment().getBuilding().getManager().getId().equals(actor.getId()));
        if (!scoped) throw new ApiException(HttpStatus.FORBIDDEN, "Resident is outside the manager's assigned buildings");
    }
}
