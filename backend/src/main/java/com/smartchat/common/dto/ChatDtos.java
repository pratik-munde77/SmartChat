package com.smartchat.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {}

    public record ConversationDto(
            UUID id,
            String title,
            List<UUID> participantIds,
            String lastMessagePreview,
            Long lastMessageAt,
            int unreadCount,
            String avatarUrl
    ) {}

    public record MessageDto(
            UUID id,
            UUID conversationId,
            UUID senderId,
            String content,
            long sentAt,
            String status,
            String mediaUrl,
            String mediaType,
            String mimeType
    ) {}

    public record SendMessageRequest(
            String content,
            String mediaUrl,
            String mediaType,
            String mimeType
    ) {}

    public record RegisterDeviceTokenRequest(
            @NotBlank String token,
            String platform
    ) {}

    public record CreateConversationRequest(
            @NotEmpty List<UUID> participantIds,
            @NotBlank String title
    ) {}

    public record SmartReplyRequest(
            UUID conversationId,
            List<String> lastMessages
    ) {}

    public record SmartReplyDto(String text, float confidence) {}
}
