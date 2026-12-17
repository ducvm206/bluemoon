package com.ducvm.backend.service;

import com.ducvm.backend.dto.response.ReportResponses;
import java.time.LocalDate;
import java.util.UUID;

public interface ReportService {
    ReportResponses.CsvExport exportRevenueCsv(LocalDate from, LocalDate to, UUID buildingId);

    ReportResponses.CsvExport exportCollectionCsv(LocalDate from, LocalDate to, UUID buildingId);

    ReportResponses.CsvExport exportDebtCsv(LocalDate asOfDate, UUID buildingId);
}
