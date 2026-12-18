package com.ducvm.backend.repository;

import com.ducvm.backend.entity.UtilityReading;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilityReadingRepository extends JpaRepository<UtilityReading, UUID> {
    List<UtilityReading> findByApartment_IdAndBillingPeriod(UUID apartmentId, LocalDate billingPeriod);

    boolean existsByApartment_IdAndFeeCategory_IdAndBillingPeriod(
        UUID apartmentId,
        UUID feeCategoryId,
        LocalDate billingPeriod
    );
}
