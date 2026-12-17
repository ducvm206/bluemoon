package com.ducvm.backend.repository;

import com.ducvm.backend.entity.InvitationCode;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationCodeRepository extends JpaRepository<InvitationCode, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitation from InvitationCode invitation where invitation.code = :code")
    Optional<InvitationCode> findByCodeForUpdate(@Param("code") String code);
}
