package com.ducvm.backend.repository;

import com.ducvm.backend.entity.FeeRate;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeeRateRepository extends JpaRepository<FeeRate, UUID> {
    List<FeeRate> findByFeeCategory_IdOrderByEffectiveFromDesc(UUID feeCategoryId);

    @Query("""
        select rate from FeeRate rate
        where rate.feeCategory.id = :categoryId
          and rate.effectiveFrom <= :effectiveDate
          and (rate.effectiveTo is null or rate.effectiveTo >= :effectiveDate)
        order by rate.effectiveFrom desc
        """)
    List<FeeRate> findEffectiveRates(
        @Param("categoryId") UUID categoryId,
        @Param("effectiveDate") LocalDate effectiveDate
    );

    default Optional<FeeRate> findEffectiveRate(UUID categoryId, LocalDate effectiveDate) {
        return findEffectiveRates(categoryId, effectiveDate).stream().findFirst();
    }

    @Query("""
        select case when count(rate) > 0 then true else false end from FeeRate rate
        where rate.feeCategory.id = :categoryId
          and (cast(:newEnd as LocalDate) is null or rate.effectiveFrom <= :newEnd)
          and (rate.effectiveTo is null or rate.effectiveTo >= :newStart)
        """)
    boolean existsOverlappingRate(
        @Param("categoryId") UUID categoryId,
        @Param("newStart") LocalDate newStart,
        @Param("newEnd") LocalDate newEnd
    );
}
