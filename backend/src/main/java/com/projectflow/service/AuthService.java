package com.projectflow.service;

import com.projectflow.dto.AuthResponse;
import com.projectflow.dto.LoginRequest;
import com.projectflow.entity.RefreshToken;
import com.projectflow.entity.Role;
import com.projectflow.entity.User;
import com.projectflow.repository.RefreshTokenRepository;
import com.projectflow.repository.UserRepository;
import com.projectflow.security.JwtService;
import com.projectflow.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    @Value("${projectflow.jwt.refresh-token-expiration-ms}")
    private long refreshTokenExpirationMs;

    @Transactional
    public AuthResponse login(LoginRequest req) {
        var authToken = new UsernamePasswordAuthenticationToken(req.username(), req.password());
        var authentication = authenticationManager.authenticate(authToken);
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();

        String accessToken = jwtService.generateAccessToken(securityUser);
        String refreshTokenValue = jwtService.generateOpaqueRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(securityUser.getUser());
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setExpiresAt(Instant.now().plus(refreshTokenExpirationMs, ChronoUnit.MILLIS));
        refreshTokenRepository.save(refreshToken);

        Set<String> roles = securityUser.getRoleNames();
        return new AuthResponse(accessToken, refreshTokenValue, securityUser.getUserId(), securityUser.getUsername(), roles);
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken stored = refreshTokenRepository.findByTokenAndRevokedFalse(refreshTokenValue)
                .orElseThrow(() -> new BadCredentialsException("Invalid or revoked refresh token"));
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Refresh token expired");
        }
        User user = stored.getUser();
        SecurityUser securityUser = new SecurityUser(user);
        String newAccessToken = jwtService.generateAccessToken(securityUser);

        // Rotate: revoke the old refresh token, issue a new one.
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        String newRefreshTokenValue = jwtService.generateOpaqueRefreshToken();
        RefreshToken newRefreshToken = new RefreshToken();
        newRefreshToken.setUser(user);
        newRefreshToken.setToken(newRefreshTokenValue);
        newRefreshToken.setExpiresAt(Instant.now().plus(refreshTokenExpirationMs, ChronoUnit.MILLIS));
        refreshTokenRepository.save(newRefreshToken);

        Set<String> roles = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        return new AuthResponse(newAccessToken, newRefreshTokenValue, user.getId(), user.getUsername(), roles);
    }
}
