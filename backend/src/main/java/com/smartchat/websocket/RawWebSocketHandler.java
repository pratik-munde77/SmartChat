package com.smartchat.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartchat.common.dto.ChatDtos;
import com.smartchat.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple raw WebSocket endpoint for the Android OkHttp client.
 * STOMP is also available at /ws for web clients.
 */
@Component
@RequiredArgsConstructor
public class RawWebSocketHandler extends TextWebSocketHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;
    private final com.smartchat.chat.ConversationParticipantRepository participants;
    private final Map<UUID, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = extractToken(session.getUri());
        if (token == null || !jwtTokenProvider.validateToken(token)) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        UUID userId = jwtTokenProvider.getUserId(token);
        sessions.put(userId, session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.values().removeIf(existing -> existing.getId().equals(session.getId()));
    }

    public void broadcast(ChatDtos.MessageDto message) {
        TextMessage payload;
        try {
            payload = new TextMessage(objectMapper.writeValueAsString(message));
        } catch (IOException ex) {
            return;
        }
        java.util.Set<UUID> allowed = participants.findByConversationId(message.conversationId()).stream()
            .map(p -> p.getId().getUserId()).collect(java.util.stream.Collectors.toSet());
        sessions.forEach((uid, session) -> {
            if (!allowed.contains(uid)) return;
            if (session.isOpen()) {
                try {
                    synchronized (session) { session.sendMessage(payload); }
                } catch (IOException ignored) {
                    // Session will be cleaned up on close.
                }
            }
        });
    }

    private String extractToken(URI uri) {
        if (uri == null) {
            return null;
        }
        return UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("token");
    }
}
