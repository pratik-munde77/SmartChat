package com.smartchat.message;

import com.smartchat.ai.EmbeddingService;
import com.smartchat.chat.Conversation;
import com.smartchat.chat.ConversationParticipantRepository;
import com.smartchat.chat.ConversationRepository;
import com.smartchat.chat.ConversationService;
import com.smartchat.common.dto.ChatDtos;
import com.smartchat.common.exception.ApiException;
import com.smartchat.notification.FcmPushService;
import com.smartchat.security.SecurityUtils;
import com.smartchat.user.User;
import com.smartchat.user.UserRepository;
import com.smartchat.websocket.ChatEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final ConversationService conversationService;
    private final UserRepository userRepository;
    private final ChatEventPublisher chatEventPublisher;
    private final FcmPushService fcmPushService;
    private final EmbeddingService embeddingService;

    @Transactional(readOnly = true)
    public List<ChatDtos.MessageDto> getMessages(UUID conversationId) {
        UUID userId = SecurityUtils.currentUserId();
        conversationService.ensureParticipant(conversationId, userId);
        return messageRepository.findByConversation_IdOrderBySentAtAsc(conversationId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ChatDtos.MessageDto sendMessage(UUID conversationId, ChatDtos.SendMessageRequest request) {
        validateSendRequest(request);

        UUID senderId = SecurityUtils.currentUserId();
        conversationService.ensureParticipant(conversationId, senderId);

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException("Conversation not found", HttpStatus.NOT_FOUND));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        String mediaType = StringUtils.hasText(request.mediaType()) ? request.mediaType() : "TEXT";
        String content = request.content() != null ? request.content() : "";

        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .content(content)
                .mediaUrl(request.mediaUrl())
                .mediaType(mediaType)
                .mimeType(request.mimeType())
                .status("SENT")
                .build();
        messageRepository.save(message);

        conversation.setUpdatedAt(message.getSentAt());
        conversationRepository.save(conversation);
        participantRepository.incrementUnreadForOthers(conversationId, senderId);

        ChatDtos.MessageDto dto = toDto(message);
        chatEventPublisher.publishMessage(dto);
        fcmPushService.notifyNewMessage(conversationId, senderId, dto);

        String embedText = buildEmbeddingText(content, mediaType);
        embeddingService.embedMessageAsync(message.getId(), embedText);

        return dto;
    }

    private void validateSendRequest(ChatDtos.SendMessageRequest request) {
        boolean hasContent = StringUtils.hasText(request.content());
        boolean hasMedia = StringUtils.hasText(request.mediaUrl());
        if (!hasContent && !hasMedia) {
            throw new ApiException("Message must have text or media", HttpStatus.BAD_REQUEST);
        }
    }

    private String buildEmbeddingText(String content, String mediaType) {
        if (StringUtils.hasText(content)) {
            return content;
        }
        return switch (mediaType) {
            case "IMAGE" -> "shared an image";
            case "VIDEO" -> "shared a video";
            case "AUDIO" -> "shared an audio message";
            case "DOCUMENT" -> "shared a document";
            default -> content;
        };
    }

    private ChatDtos.MessageDto toDto(Message message) {
        return new ChatDtos.MessageDto(
                message.getId(),
                message.getConversation().getId(),
                message.getSender().getId(),
                message.getContent(),
                message.getSentAt().toEpochMilli(),
                message.getStatus(),
                message.getMediaUrl(),
                message.getMediaType(),
                message.getMimeType()
        );
    }
}
