package com.ducvm.backend.service.impl;

import com.ducvm.backend.dto.request.AuthRequests;
import com.ducvm.backend.dto.response.AuthResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.entity.ApartmentResident;
import com.ducvm.backend.entity.RefreshToken;
import com.ducvm.backend.entity.Resident;
import com.ducvm.backend.entity.User;
import com.ducvm.backend.enums.RoleName;
import com.ducvm.backend.enums.UserStatus;
import com.ducvm.backend.exception.ApiException;
import com.ducvm.backend.repository.ApartmentResidentRepository;
import com.ducvm.backend.repository.InvitationCodeRepository;
import com.ducvm.backend.repository.RefreshTokenRepository;
import com.ducvm.backend.repository.ResidentRepository;
import com.ducvm.backend.repository.RoleRepository;
import com.ducvm.backend.repository.UserRepository;
import com.ducvm.backend.security.JwtProperties;
import com.ducvm.backend.security.JwtService;
import com.ducvm.backend.security.UserPrincipal;
import com.ducvm.backend.service.AuthenticationService;
import com.ducvm.backend.util.Utils;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthenticationServiceImpl implements AuthenticationService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long REFRESH_TOKEN_TTL_DAYS = 30;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ResidentRepository residentRepository;
    private final InvitationCodeRepository invitationCodeRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    @Override
    public AuthResponses.CurrentUser registerResident(AuthRequests.RegisterResident request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        var invitation = invitationCodeRepository.findByCodeForUpdate(request.invitationCode().trim())
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invitation code is invalid or expired"));
        if (invitation.getUsedAt() != null || !invitation.getExpiresAt().isAfter(OffsetDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invitation code is invalid or expired");
        }

        User user = new User();
        user.setRole(roleRepository.findByName(RoleName.RESIDENT.getValue())
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "RESIDENT role is not configured")));
        user.setEmail(Utils.normalizeEmail(request.email()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setStatus(UserStatus.ACTIVE.getValue());
        user = userRepository.save(user);

        Resident resident = new Resident();
        resident.setUser(user);
        resident.setFullName(user.getFullName());
        resident.setEmail(user.getEmail());
        resident.setPhone(user.getPhone());
        resident = residentRepository.save(resident);

        ApartmentResident link = new ApartmentResident();
        link.setApartment(invitation.getApartment());
        link.setResident(resident);
        link.setRelationship(invitation.getRelationship());
        link.setPrimary(invitation.isPrimary());
        link.setStartDate(java.time.LocalDate.now());
        apartmentResidentRepository.save(link);

        invitation.setUsedAt(OffsetDateTime.now());
        invitationCodeRepository.save(invitation);
        return currentUser(user);
    }

    @Override
    public AuthResponses.Token authenticate(String email, String password) {
        User user = userRepository.findByEmail(Utils.normalizeEmail(email))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())
            || !UserStatus.ACTIVE.getValue().equals(user.getStatus())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        }
        user.setLastLoginAt(OffsetDateTime.now());
        userRepository.save(user);
        return issueTokens(user);
    }

    @Override
    public AuthResponses.Token refreshAccessToken(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired"));
        OffsetDateTime now = OffsetDateTime.now();
        if (stored.getRevokedAt() != null || !stored.getExpiresAt().isAfter(now)
            || !UserStatus.ACTIVE.getValue().equals(stored.getUser().getStatus())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired");
        }
        stored.setRevokedAt(now);
        refreshTokenRepository.save(stored);
        return issueTokens(stored.getUser());
    }

    @Override
    public OperationResponse revokeRefreshToken(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hash(refreshToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(OffsetDateTime.now());
                refreshTokenRepository.save(token);
            }
        });
        return new OperationResponse(true, "Refresh token revoked");
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponses.CurrentUser getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        return currentUser(user);
    }

    @Override
    public OperationResponse changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User was not found"));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenRepository.findByUser_IdAndRevokedAtIsNull(userId).forEach(token -> {
            token.setRevokedAt(OffsetDateTime.now());
            refreshTokenRepository.save(token);
        });
        return new OperationResponse(true, "Password changed successfully");
    }

    private AuthResponses.Token issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        byte[] random = new byte[48];
        SECURE_RANDOM.nextBytes(random);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);

        RefreshToken stored = new RefreshToken();
        stored.setUser(user);
        stored.setTokenHash(hash(refreshToken));
        stored.setExpiresAt(OffsetDateTime.now().plusDays(REFRESH_TOKEN_TTL_DAYS));
        refreshTokenRepository.save(stored);
        return new AuthResponses.Token("Bearer", accessToken, refreshToken, jwtProperties.getAccessTokenTtl().toSeconds());
    }

    private static AuthResponses.CurrentUser currentUser(User user) {
        return new AuthResponses.CurrentUser(
            user.getId(), user.getEmail(), user.getFullName(), RoleName.valueOf(user.getRole().getName()),
            UserStatus.valueOf(user.getStatus()), user.getEmailVerifiedAt()
        );
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
