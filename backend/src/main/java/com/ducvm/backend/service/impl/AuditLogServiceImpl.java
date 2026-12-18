package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.AuditLogResponse;
import com.ducvm.backend.entity.AuditLog;
import com.ducvm.backend.repository.AuditLogRepository;
import com.ducvm.backend.service.AuditLogService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuditLogServiceImpl implements AuditLogService {
    private final AuditLogRepository auditLogRepository;

    @Override
    public AuditLogResponse record(AuditLog auditLog) {
        return ServiceResponseMapper.toResponse(auditLogRepository.save(auditLog));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> findLogs(
        String entityType,
        String entityId,
        UUID userId,
        Pageable pageable
    ) {
        return auditLogRepository.searchLogs(entityType, entityId, userId, pageable)
            .map(ServiceResponseMapper::toResponse);
    }
}
