package com.ducvm.backend.repository;

import com.ducvm.backend.entity.AuditLog;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query("""
        select log from AuditLog log
        where (:entityType is null or log.entityType = :entityType)
          and (:entityId is null or log.entityId = :entityId)
          and (:userId is null or log.user.id = :userId)
        order by log.createdAt desc
        """)
    Page<AuditLog> searchLogs(
        @Param("entityType") String entityType,
        @Param("entityId") String entityId,
        @Param("userId") UUID userId,
        Pageable pageable
    );
}
