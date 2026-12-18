package com.ducvm.backend.service;

import com.ducvm.backend.entity.FeeCategory;
import com.ducvm.backend.entity.FeeRate;
import com.ducvm.backend.dto.response.FeeResponses;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeManagementService {
    FeeResponses.Category createFeeCategory(FeeCategory feeCategory);

    Optional<FeeResponses.Category> findFeeCategory(UUID feeCategoryId);

    List<FeeResponses.Category> findFeeCategories(boolean activeOnly);

    FeeResponses.Category updateFeeCategory(UUID feeCategoryId, FeeCategory changes);

    FeeResponses.Category deactivateFeeCategory(UUID feeCategoryId);

    FeeResponses.Rate addFeeRate(UUID feeCategoryId, FeeRate feeRate);

    List<FeeResponses.Rate> findFeeRates(UUID feeCategoryId);

    Optional<FeeResponses.Rate> findEffectiveFeeRate(UUID feeCategoryId, LocalDate effectiveDate);
}
