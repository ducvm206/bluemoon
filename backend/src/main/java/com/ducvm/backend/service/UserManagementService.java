package com.ducvm.backend.service;

import com.ducvm.backend.entity.User;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserManagementService {
    User createUser(User user, RoleName role);

    Optional<User> findUser(UUID userId);

    Page<User> findUsers(Pageable pageable);

    User updateUser(UUID userId, User changes);

    User setUserStatus(UUID userId, UserStatus status);

    void deleteUser(UUID userId);
}
