package com.smartchat.websocket;

import com.smartchat.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final com.smartchat.chat.ConversationParticipantRepository participants;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = resolveToken(accessor);
            if (token != null && jwtTokenProvider.validateToken(token)) {
                UUID userId = jwtTokenProvider.getUserId(token);
                User principal = new User(userId.toString(), "", Collections.emptyList());
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                accessor.setUser(authentication);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                throw new org.springframework.security.access.AccessDeniedException("Unauthorized");
            }
        }
        if (accessor != null && StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            String prefix = "/topic/conversations/";
            try {
                if (accessor.getUser() == null || destination == null || !destination.startsWith(prefix)) throw new IllegalArgumentException();
                UUID conversation = UUID.fromString(destination.substring(prefix.length()));
                UUID user = UUID.fromString(accessor.getUser().getName());
                if (participants.findByConversationIdAndIdUserId(conversation, user).isEmpty()) throw new IllegalArgumentException();
            } catch (Exception e) { throw new org.springframework.security.access.AccessDeniedException("Forbidden subscription"); }
        }
        if (accessor != null && StompCommand.SEND.equals(accessor.getCommand())) {
            throw new org.springframework.security.access.AccessDeniedException("Use the authenticated message API");
        }
        return message;
    }

    private String resolveToken(StompHeaderAccessor accessor) {
        List<String> authorization = accessor.getNativeHeader("Authorization");
        if (authorization != null && !authorization.isEmpty()) {
            String header = authorization.get(0);
            if (header.startsWith("Bearer ")) {
                return header.substring(7);
            }
        }
        List<String> tokenHeader = accessor.getNativeHeader("token");
        if (tokenHeader != null && !tokenHeader.isEmpty()) {
            return tokenHeader.get(0);
        }
        return null;
    }
}
