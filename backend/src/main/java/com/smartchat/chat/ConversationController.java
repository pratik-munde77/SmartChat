package com.smartchat.chat;

import com.smartchat.common.dto.ChatDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final com.smartchat.message.MessageService messageService;

    @GetMapping
    public List<ChatDtos.ConversationDto> getConversations() {
        return conversationService.getConversationsForCurrentUser();
    }

    @PostMapping
    public ChatDtos.ConversationDto createConversation(
            @Valid @RequestBody ChatDtos.CreateConversationRequest request
    ) {
        return conversationService.createConversation(request);
    }

    @GetMapping("/{id}/messages")
    public List<ChatDtos.MessageDto> getMessages(@PathVariable UUID id) {
        return messageService.getMessages(id);
    }

    @PostMapping("/{id}/messages")
    public ChatDtos.MessageDto sendMessage(
            @PathVariable UUID id,
            @Valid @RequestBody ChatDtos.SendMessageRequest request
    ) {
        return messageService.sendMessage(id, request);
    }

    @PostMapping("/{id}/read")
    public void markAsRead(@PathVariable UUID id) {
        conversationService.markAsRead(id);
    }
}
