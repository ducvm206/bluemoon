package com.ducvm.backend.service;

import com.ducvm.backend.entity.UtilityReading;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UtilityReadingService {
    UtilityReading recordReading(UtilityReading reading);

    Optional<UtilityReading> findReading(UUID readingId);

    List<UtilityReading> findReadings(UUID apartmentId, LocalDate billingPeriod);

    UtilityReading updateReading(UUID readingId, UtilityReading changes);
}
