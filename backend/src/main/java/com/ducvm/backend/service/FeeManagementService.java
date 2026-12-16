package com.ducvm.backend.service;

import com.ducvm.backend.entity.FeeCategory;
import com.ducvm.backend.entity.FeeRate;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeManagementService {
    FeeCategory createFeeCategory(FeeCategory feeCategory);

    Optional<FeeCategory> findFeeCategory(UUID feeCategoryId);

    List<FeeCategory> findFeeCategories(boolean activeOnly);

    FeeCategory updateFeeCategory(UUID feeCategoryId, FeeCategory changes);

    FeeCategory deactivateFeeCategory(UUID feeCategoryId);

    FeeRate addFeeRate(UUID feeCategoryId, FeeRate feeRate);

    List<FeeRate> findFeeRates(UUID feeCategoryId);

    Optional<FeeRate> findEffectiveFeeRate(UUID feeCategoryId, LocalDate effectiveDate);
}
