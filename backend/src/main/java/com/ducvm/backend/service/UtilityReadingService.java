package com.ducvm.backend.service;

import com.ducvm.backend.entity.UtilityReading;
import com.ducvm.backend.dto.response.UtilityReadingResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UtilityReadingService {
    UtilityReadingResponse recordReading(UtilityReading reading);

    Optional<UtilityReadingResponse> findReading(UUID readingId);

    List<UtilityReadingResponse> findReadings(UUID apartmentId, LocalDate billingPeriod);

    UtilityReadingResponse updateReading(UUID readingId, UtilityReading changes);
}
