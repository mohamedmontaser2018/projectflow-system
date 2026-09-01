package com.projectflow.dto;

import java.util.Set;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        Long userId,
        String username,
        Set<String> roles
) {}
