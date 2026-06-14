package com.smartchat.websocket;

import com.smartchat.common.dto.ChatDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final RawWebSocketHandler rawWebSocketHandler;

    public void publishMessage(ChatDtos.MessageDto message) {
        messagingTemplate.convertAndSend(
                "/topic/conversations/" + message.conversationId(),
                message
        );
        rawWebSocketHandler.broadcast(message);
    }
}
