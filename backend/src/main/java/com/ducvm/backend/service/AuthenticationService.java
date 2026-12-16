package com.ducvm.backend.service;

import com.ducvm.backend.entity.User;
import java.util.UUID;

public interface AuthenticationService {
    User registerResident(String email, String password, String invitationCode);

    User authenticate(String email, String password);

    String refreshAccessToken(String refreshToken);

    void revokeRefreshToken(String refreshToken);

    User getCurrentUser(UUID userId);

    void changePassword(UUID userId, String currentPassword, String newPassword);
}
