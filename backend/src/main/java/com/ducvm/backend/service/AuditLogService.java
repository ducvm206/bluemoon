package com.ducvm.backend.service;

import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.dto.response.AuditLogResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {
    AuditLogResponse record(AuditLog auditLog);

    Page<AuditLogResponse> findLogs(String entityType, String entityId, UUID userId, Pageable pageable);
}
