package com.smartchat.ai;

import com.smartchat.common.dto.ChatDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final SmartReplyService smartReplyService;

    @PostMapping("/smart-replies")
    public List<ChatDtos.SmartReplyDto> getSmartReplies(@RequestBody ChatDtos.SmartReplyRequest request) {
        return smartReplyService.generateReplies(request);
    }
}
