package com.smartchat.ai;

import com.smartchat.common.dto.ChatDtos;
import com.smartchat.config.SmartChatProperties;
import com.smartchat.security.SecurityUtils;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SmartReplyService {

    private final SmartChatProperties properties;
    private final EmbeddingService embeddingService;

    public List<ChatDtos.SmartReplyDto> generateReplies(ChatDtos.SmartReplyRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        List<String> personalizedExamples = findPersonalizedExamples(userId, request);

        if (properties.gemini().apiKey() == null || properties.gemini().apiKey().isBlank()) {
            return buildRepliesFromExamples(personalizedExamples);
        }

        try {
            GoogleAiGeminiChatModel model = GoogleAiGeminiChatModel.builder()
                    .apiKey(properties.gemini().apiKey())
                    .modelName(properties.gemini().model())
                    .build();

            String context = String.join("\n", request.lastMessages());
            String styleGuide = personalizedExamples.isEmpty()
                    ? ""
                    : "\nThe user often replies in a style like these past messages:\n"
                    + String.join("\n", personalizedExamples);

            String prompt = """
                    You are a helpful assistant generating short, natural smart replies for a chat app.
                    Based on the recent messages below, suggest exactly 3 brief reply options that match the user's communication style.
                    Return only the replies, one per line, without numbering or bullets.
                    
                    Recent messages:
                    %s
                    %s
                    """.formatted(context, styleGuide);

            String response = model.generate(prompt);
            List<ChatDtos.SmartReplyDto> replies = parseReplies(response);
            return replies.isEmpty() ? buildRepliesFromExamples(personalizedExamples) : replies;
        } catch (Exception ex) {
            return buildRepliesFromExamples(personalizedExamples);
        }
    }

    private List<String> findPersonalizedExamples(UUID userId, ChatDtos.SmartReplyRequest request) {
        if (request.lastMessages() == null || request.lastMessages().isEmpty()) {
            return List.of();
        }
        String query = request.lastMessages().get(request.lastMessages().size() - 1);
        if (!StringUtils.hasText(query)) {
            return List.of();
        }
        return embeddingService.findSimilarUserMessages(userId, query, 5);
    }

    private List<ChatDtos.SmartReplyDto> parseReplies(String response) {
        List<ChatDtos.SmartReplyDto> replies = new ArrayList<>();
        for (String line : response.split("\n")) {
            String trimmed = line.replaceAll("^[-•\\d. )]+", "").trim();
            if (!trimmed.isBlank() && replies.size() < 3) {
                replies.add(new ChatDtos.SmartReplyDto(trimmed, 0.9f));
            }
        }
        return replies;
    }

    private List<ChatDtos.SmartReplyDto> buildRepliesFromExamples(List<String> examples) {
        Set<String> unique = new LinkedHashSet<>();
        for (String example : examples) {
            if (StringUtils.hasText(example) && unique.size() < 3) {
                unique.add(example.length() > 80 ? example.substring(0, 80) : example);
            }
        }
        if (!unique.isEmpty()) {
            return unique.stream()
                    .map(text -> new ChatDtos.SmartReplyDto(text, 0.85f))
                    .collect(Collectors.toList());
        }
        return fallbackReplies();
    }

    private List<ChatDtos.SmartReplyDto> fallbackReplies() {
        return List.of(
                new ChatDtos.SmartReplyDto("Sounds good!", 0.7f),
                new ChatDtos.SmartReplyDto("I'll get back to you soon", 0.7f),
                new ChatDtos.SmartReplyDto("Thanks!", 0.7f)
        );
    }
}
