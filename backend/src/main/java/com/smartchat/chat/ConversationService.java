package com.smartchat.chat;

import com.smartchat.common.dto.ChatDtos;
import com.smartchat.common.exception.ApiException;
import com.smartchat.message.Message;
import com.smartchat.message.MessageRepository;
import com.smartchat.security.SecurityUtils;
import com.smartchat.user.User;
import com.smartchat.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ChatDtos.ConversationDto> getConversationsForCurrentUser() {
        UUID userId = SecurityUtils.currentUserId();
        return conversationRepository.findAllByUserId(userId).stream()
                .map(conversation -> toDto(conversation, userId))
                .toList();
    }

    @Transactional
    public ChatDtos.ConversationDto createConversation(ChatDtos.CreateConversationRequest request) {
        UUID currentUserId = SecurityUtils.currentUserId();
        List<UUID> participantIds = new ArrayList<>(request.participantIds());
        if (!participantIds.contains(currentUserId)) {
            participantIds.add(currentUserId);
        }

        Conversation conversation = Conversation.builder()
                .title(request.title())
                .build();
        conversationRepository.save(conversation);

        for (UUID participantId : participantIds) {
            User user = userRepository.findById(participantId)
                    .orElseThrow(() -> new ApiException("Participant not found", HttpStatus.NOT_FOUND));
            ConversationParticipant participant = ConversationParticipant.builder()
                    .id(new ConversationParticipantId(conversation.getId(), user.getId()))
                    .conversation(conversation)
                    .user(user)
                    .unreadCount(0)
                    .build();
            participantRepository.save(participant);
        }

        return toDto(conversation, currentUserId);
    }

    @Transactional
    public void markAsRead(UUID conversationId) {
        UUID userId = SecurityUtils.currentUserId();
        ensureParticipant(conversationId, userId);
        participantRepository.clearUnread(conversationId, userId);
    }

    public void ensureParticipant(UUID conversationId, UUID userId) {
        participantRepository.findByConversationIdAndIdUserId(conversationId, userId)
                .orElseThrow(() -> new ApiException("Conversation not found", HttpStatus.NOT_FOUND));
    }

    private ChatDtos.ConversationDto toDto(Conversation conversation, UUID currentUserId) {
        List<ConversationParticipant> participants = participantRepository.findByConversationId(conversation.getId());
        List<UUID> participantIds = participants.stream()
                .map(p -> p.getId().getUserId())
                .toList();

        int unread = participants.stream()
                .filter(p -> p.getId().getUserId().equals(currentUserId))
                .findFirst()
                .map(ConversationParticipant::getUnreadCount)
                .orElse(0);

        List<Message> messages = messageRepository.findByConversation_IdOrderBySentAtAsc(conversation.getId());
        Message lastMessage = messages.isEmpty() ? null : messages.get(messages.size() - 1);

        String preview = null;
        if (lastMessage != null) {
            preview = buildPreview(lastMessage);
        }

        return new ChatDtos.ConversationDto(
                conversation.getId(),
                conversation.getTitle(),
                participantIds,
                preview,
                lastMessage != null ? lastMessage.getSentAt().toEpochMilli() : null,
                unread,
                null
        );
    }

    private String buildPreview(com.smartchat.message.Message message) {
        if (message.getContent() != null && !message.getContent().isBlank()) {
            return message.getContent();
        }
        return switch (message.getMediaType() != null ? message.getMediaType() : "TEXT") {
            case "IMAGE" -> "📷 Photo";
            case "VIDEO" -> "🎬 Video";
            case "AUDIO" -> "🎵 Audio";
            case "DOCUMENT" -> "📎 Document";
            default -> message.getContent();
        };
    }
}
