package com.ducvm.backend.security;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtService {
    private static final String ROLES_CLAIM = "roles";

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final JwtProperties jwtProperties;

    public String generateAccessToken(UserDetails userDetails) {
        Instant issuedAt = Instant.now();
        List<String> roles = userDetails.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(jwtProperties.getIssuer())
            .issuedAt(issuedAt)
            .expiresAt(issuedAt.plus(jwtProperties.getAccessTokenTtl()))
            .subject(userDetails.getUsername())
            .claim(ROLES_CLAIM, roles)
            .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public String extractUsername(String token) {
        return decode(token).getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        if (!userDetails.isEnabled()
            || !userDetails.isAccountNonLocked()
            || !userDetails.isAccountNonExpired()
            || !userDetails.isCredentialsNonExpired()) {
            return false;
        }

        try {
            Jwt jwt = decode(token);
            return userDetails.getUsername().equals(jwt.getSubject())
                && jwt.getExpiresAt() != null
                && jwt.getExpiresAt().isAfter(Instant.now());
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private Jwt decode(String token) {
        return jwtDecoder.decode(token);
    }
}
