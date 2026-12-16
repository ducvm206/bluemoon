package com.ducvm.backend.service;

import com.ducvm.backend.entity.AuditLog;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {
    AuditLog record(AuditLog auditLog);

    Page<AuditLog> findLogs(String entityType, String entityId, UUID userId, Pageable pageable);
}
