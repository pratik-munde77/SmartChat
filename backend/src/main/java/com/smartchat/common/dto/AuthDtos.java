package com.smartchat.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank String idToken
    ) {}

    public record RegisterRequest(
            @NotBlank String idToken,
            @NotBlank @Size(max = 100) String displayName
    ) {}

    public record AuthResponse(
            String accessToken,
            UserDto user
    ) {}
}
