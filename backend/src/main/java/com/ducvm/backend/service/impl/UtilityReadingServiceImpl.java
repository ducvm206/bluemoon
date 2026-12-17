package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.UtilityReadingResponse;
import com.ducvm.backend.entity.UtilityReading;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.InvoiceRepository;
import com.ducvm.backend.repository.UtilityReadingRepository;
import com.ducvm.backend.service.UtilityReadingService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UtilityReadingServiceImpl implements UtilityReadingService {
    private final UtilityReadingRepository utilityReadingRepository;
    private final InvoiceRepository invoiceRepository;

    @Override
    public UtilityReadingResponse recordReading(UtilityReading reading) {
        validate(reading);
        if (utilityReadingRepository.existsByApartment_IdAndFeeCategory_IdAndBillingPeriod(
            reading.getApartment().getId(), reading.getFeeCategory().getId(), reading.getBillingPeriod())) {
            throw new ApiException(HttpStatus.CONFLICT, "A utility reading already exists for this period");
        }
        return ServiceResponseMapper.toResponse(utilityReadingRepository.save(reading));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UtilityReadingResponse> findReading(UUID readingId) {
        return utilityReadingRepository.findById(readingId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UtilityReadingResponse> findReadings(UUID apartmentId, LocalDate billingPeriod) {
        if (apartmentId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Apartment ID is required for utility reading search");
        }
        return utilityReadingRepository.findByApartment_IdAndBillingPeriod(apartmentId, billingPeriod)
            .stream().map(ServiceResponseMapper::toResponse).toList();
    }

    @Override
    public UtilityReadingResponse updateReading(UUID readingId, UtilityReading changes) {
        UtilityReading reading = utilityReadingRepository.findById(readingId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Utility reading was not found"));
        if (invoiceRepository.existsByApartment_IdAndBillingPeriod(
            reading.getApartment().getId(), reading.getBillingPeriod())) {
            throw new ApiException(HttpStatus.CONFLICT, "A utility reading cannot be changed after invoice generation");
        }
        validate(changes);
        reading.setApartment(changes.getApartment());
        reading.setFeeCategory(changes.getFeeCategory());
        reading.setBillingPeriod(changes.getBillingPeriod());
        reading.setPreviousReading(changes.getPreviousReading());
        reading.setCurrentReading(changes.getCurrentReading());
        reading.setNotes(changes.getNotes());
        return ServiceResponseMapper.toResponse(utilityReadingRepository.save(reading));
    }

    private void validate(UtilityReading reading) {
        if (reading.getApartment() == null || reading.getFeeCategory() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Apartment and fee category are required");
        }
        if (reading.getBillingPeriod() == null || reading.getBillingPeriod().getDayOfMonth() != 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Billing period must be the first day of a month");
        }
        if (reading.getPreviousReading() == null || reading.getCurrentReading() == null
            || reading.getPreviousReading().signum() < 0
            || reading.getCurrentReading().compareTo(reading.getPreviousReading()) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                "Current reading must be greater than or equal to previous reading");
        }
    }
}
