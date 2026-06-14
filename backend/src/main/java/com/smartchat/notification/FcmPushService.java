package com.smartchat.notification;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.smartchat.chat.ConversationParticipantRepository;
import com.smartchat.common.dto.ChatDtos;
import com.smartchat.config.SmartChatProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FcmPushService {

    private final DeviceTokenRepository deviceTokenRepository;
    private final ConversationParticipantRepository participantRepository;
    private final SmartChatProperties properties;
    private boolean enabled;

    @PostConstruct
    void init() {
        String credentialsPath = properties.firebase().credentialsPath();
        if (credentialsPath == null || credentialsPath.isBlank()) {
            log.warn("Firebase credentials not configured; push notifications disabled");
            return;
        }
        try (FileInputStream stream = new FileInputStream(credentialsPath)) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(stream))
                    .setProjectId(properties.firebase().projectId())
                    .build();
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
            }
            enabled = true;
            log.info("Firebase Cloud Messaging initialized");
        } catch (IOException ex) {
            log.error("Failed to initialize Firebase", ex);
        }
    }

    public void notifyNewMessage(UUID conversationId, UUID senderId, ChatDtos.MessageDto message) {
        if (!enabled) {
            return;
        }

        List<UUID> recipientIds = participantRepository.findByConversationId(conversationId).stream()
                .map(p -> p.getId().getUserId())
                .filter(id -> !id.equals(senderId))
                .toList();
        if (recipientIds.isEmpty()) {
            return;
        }

        List<DeviceToken> tokens = deviceTokenRepository.findByUser_IdIn(recipientIds);
        if (tokens.isEmpty()) {
            return;
        }

        String title = "New message";
        String body = buildBody(message);

        for (DeviceToken deviceToken : tokens) {
            try {
                Message fcmMessage = Message.builder()
                        .setToken(deviceToken.getToken())
                        .setNotification(Notification.builder()
                                .setTitle(title)
                                .setBody(body)
                                .build())
                        .putData("conversationId", message.conversationId().toString())
                        .putData("messageId", message.id().toString())
                        .putData("mediaType", message.mediaType() != null ? message.mediaType() : "TEXT")
                        .build();
                FirebaseMessaging.getInstance().send(fcmMessage);
            } catch (FirebaseMessagingException ex) {
                log.warn("FCM send failed for token {}: {}", deviceToken.getToken(), ex.getMessage());
                if (isInvalidToken(ex)) {
                    deviceTokenRepository.delete(deviceToken);
                }
            }
        }
    }

    private String buildBody(ChatDtos.MessageDto message) {
        if ("IMAGE".equals(message.mediaType())) {
            return message.content() != null && !message.content().isBlank()
                    ? message.content()
                    : "📷 Photo";
        }
        return message.content() != null ? message.content() : "New message";
    }

    private boolean isInvalidToken(FirebaseMessagingException ex) {
        return ex.getMessagingErrorCode() != null
                && ex.getMessagingErrorCode().name().contains("UNREGISTERED");
    }
}
