package com.smartchat.common.dto;

import com.smartchat.user.User;

import java.util.UUID;

public record UserDto(
        UUID id,
        String username,
        String displayName,
        String avatarUrl,
        String status
) {
    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getAvatarUrl(),
                user.getStatus()
        );
    }
}
