package com.ducvm.backend.service;

import java.time.LocalDate;
import java.util.UUID;

public interface ReportService {
    byte[] exportRevenueCsv(LocalDate from, LocalDate to, UUID buildingId);

    byte[] exportCollectionCsv(LocalDate from, LocalDate to, UUID buildingId);

    byte[] exportDebtCsv(LocalDate asOfDate, UUID buildingId);
}
