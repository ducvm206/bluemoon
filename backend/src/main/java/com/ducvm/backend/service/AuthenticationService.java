package com.ducvm.backend.service;

import com.ducvm.backend.dto.request.AuthRequests;
import com.ducvm.backend.dto.response.AuthResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import java.util.UUID;

public interface AuthenticationService {
    AuthResponses.CurrentUser registerResident(AuthRequests.RegisterResident request);

    AuthResponses.Token authenticate(String email, String password);

    AuthResponses.Token refreshAccessToken(String refreshToken);

    OperationResponse revokeRefreshToken(String refreshToken);

    AuthResponses.CurrentUser getCurrentUser(UUID userId);

    OperationResponse changePassword(UUID userId, String currentPassword, String newPassword);
}
