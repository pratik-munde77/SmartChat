package com.smartchat.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Size(min = 6) String password,
            @NotBlank @Size(max = 100) String displayName
    ) {}

    public record AuthResponse(
            String accessToken,
            UserDto user
    ) {}
}
