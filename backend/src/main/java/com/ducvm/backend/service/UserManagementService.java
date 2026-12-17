package com.ducvm.backend.service;

import com.ducvm.backend.entity.User;
import com.ducvm.backend.dto.response.UserResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserManagementService {
    UserResponse createUser(User user, RoleName role);

    Optional<UserResponse> findUser(UUID userId);

    Page<UserResponse> findUsers(Pageable pageable);

    UserResponse updateUser(UUID userId, User changes);

    UserResponse setUserStatus(UUID userId, UserStatus status);

    OperationResponse deleteUser(UUID userId);
}
