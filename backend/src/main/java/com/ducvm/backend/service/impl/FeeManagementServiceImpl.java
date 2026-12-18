package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.FeeResponses;
import com.ducvm.backend.entity.FeeCategory;
import com.ducvm.backend.entity.FeeRate;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.FeeCategoryRepository;
import com.ducvm.backend.repository.FeeRateRepository;
import com.ducvm.backend.service.FeeManagementService;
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
public class FeeManagementServiceImpl implements FeeManagementService {
    private final FeeCategoryRepository feeCategoryRepository;
    private final FeeRateRepository feeRateRepository;

    @Override
    public FeeResponses.Category createFeeCategory(FeeCategory feeCategory) {
        if (feeCategoryRepository.existsByNameIgnoreCase(feeCategory.getName())) {
            throw new ApiException(HttpStatus.CONFLICT, "A fee category with this name already exists");
        }
        return ServiceResponseMapper.toResponse(feeCategoryRepository.save(feeCategory));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FeeResponses.Category> findFeeCategory(UUID feeCategoryId) {
        return feeCategoryRepository.findById(feeCategoryId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeResponses.Category> findFeeCategories(boolean activeOnly) {
        List<FeeCategory> categories = activeOnly
            ? feeCategoryRepository.findByActiveTrue()
            : feeCategoryRepository.findAll();
        return categories.stream().map(ServiceResponseMapper::toResponse).toList();
    }

    @Override
    public FeeResponses.Category updateFeeCategory(UUID feeCategoryId, FeeCategory changes) {
        FeeCategory category = categoryOrNotFound(feeCategoryId);
        if (!category.getName().equalsIgnoreCase(changes.getName())
            && feeCategoryRepository.existsByNameIgnoreCase(changes.getName())) {
            throw new ApiException(HttpStatus.CONFLICT, "A fee category with this name already exists");
        }
        category.setName(changes.getName());
        category.setDescription(changes.getDescription());
        category.setCalculationMethod(changes.getCalculationMethod());
        category.setUnit(changes.getUnit());
        category.setActive(changes.isActive());
        return ServiceResponseMapper.toResponse(feeCategoryRepository.save(category));
    }

    @Override
    public FeeResponses.Category deactivateFeeCategory(UUID feeCategoryId) {
        FeeCategory category = categoryOrNotFound(feeCategoryId);
        category.setActive(false);
        return ServiceResponseMapper.toResponse(feeCategoryRepository.save(category));
    }

    @Override
    public FeeResponses.Rate addFeeRate(UUID feeCategoryId, FeeRate feeRate) {
        FeeCategory category = categoryOrNotFound(feeCategoryId);
        if (feeRate.getEffectiveTo() != null
            && feeRate.getEffectiveTo().isBefore(feeRate.getEffectiveFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rate end date must be on or after its start date");
        }
        if (feeRateRepository.existsOverlappingRate(
            feeCategoryId, feeRate.getEffectiveFrom(), feeRate.getEffectiveTo())) {
            throw new ApiException(HttpStatus.CONFLICT, "The rate date range overlaps an existing rate");
        }
        feeRate.setFeeCategory(category);
        return ServiceResponseMapper.toResponse(feeRateRepository.save(feeRate));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeResponses.Rate> findFeeRates(UUID feeCategoryId) {
        if (!feeCategoryRepository.existsById(feeCategoryId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Fee category was not found");
        }
        return feeRateRepository.findByFeeCategory_IdOrderByEffectiveFromDesc(feeCategoryId)
            .stream().map(ServiceResponseMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FeeResponses.Rate> findEffectiveFeeRate(UUID feeCategoryId, LocalDate effectiveDate) {
        return feeRateRepository.findEffectiveRate(feeCategoryId, effectiveDate)
            .map(ServiceResponseMapper::toResponse);
    }

    private FeeCategory categoryOrNotFound(UUID id) {
        return feeCategoryRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category was not found"));
    }
}
