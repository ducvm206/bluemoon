package com.ducvm.backend.controller;

import com.ducvm.backend.dto.request.AuthRequests;
import com.ducvm.backend.dto.response.ApiResponse;
import com.ducvm.backend.dto.response.AuthResponses;
import com.ducvm.backend.dto.response.OperationResponse;
import com.ducvm.backend.service.AuthenticationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationService authenticationService;
    private final ControllerSupport controllerSupport;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponses.CurrentUser>> register(
        @Valid @RequestBody AuthRequests.RegisterResident request
    ) {
        var result = authenticationService.registerResident(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(201, result));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponses.Token> login(@Valid @RequestBody AuthRequests.Login request) {
        return ApiResponse.of(200, authenticationService.authenticate(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponses.Token> refresh(@Valid @RequestBody AuthRequests.RefreshToken request) {
        return ApiResponse.of(200, authenticationService.refreshAccessToken(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<OperationResponse> logout(@Valid @RequestBody AuthRequests.Logout request) {
        return ApiResponse.of(200, authenticationService.revokeRefreshToken(request.refreshToken()));
    }

    @GetMapping("/me")
    public ApiResponse<AuthResponses.CurrentUser> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.of(200, authenticationService.getCurrentUser(controllerSupport.currentUserId(jwt)));
    }

    @PostMapping("/change-password")
    public ApiResponse<OperationResponse> changePassword(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody AuthRequests.ChangePassword request
    ) {
        return ApiResponse.of(200, authenticationService.changePassword(
            controllerSupport.currentUserId(jwt), request.currentPassword(), request.newPassword()));
    }
}
