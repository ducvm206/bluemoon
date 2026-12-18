package com.ducvm.backend.repository;

import com.ducvm.backend.entity.FeeCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeCategoryRepository extends JpaRepository<FeeCategory, UUID> {
    List<FeeCategory> findByActiveTrue();

    boolean existsByNameIgnoreCase(String name);
}
