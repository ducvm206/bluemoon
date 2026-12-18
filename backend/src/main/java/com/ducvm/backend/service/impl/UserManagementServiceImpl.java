package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.response.UserResponse;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.RoleRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.service.UserManagementService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserManagementServiceImpl implements UserManagementService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse createUser(User user, RoleName roleName) {
        userRepository.findByEmail(user.getEmail()).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        });
        var role = roleRepository.findByName(roleName.getValue())
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Configured role was not found"));
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
        if (user.getStatus() == null) {
            user.setStatus(UserStatus.ACTIVE.getValue());
        }
        return ServiceResponseMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserResponse> findUser(UUID userId) {
        return userRepository.findById(userId).map(ServiceResponseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> findUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(ServiceResponseMapper::toResponse);
    }

    @Override
    public UserResponse updateUser(UUID userId, User changes) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        user.setFullName(changes.getFullName());
        user.setPhone(changes.getPhone());
        user.setAvatarUrl(changes.getAvatarUrl());
        return ServiceResponseMapper.toResponse(userRepository.save(user));
    }

    @Override
    public UserResponse setUserStatus(UUID userId, UserStatus status) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        user.setStatus(status.getValue());
        return ServiceResponseMapper.toResponse(userRepository.save(user));
    }

    @Override
    public OperationResponse deleteUser(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "User was not found");
        }
        userRepository.deleteById(userId);
        return new OperationResponse(true, "User deleted successfully");
    }
}
