package com.smartchat.ai;

import com.pgvector.PGvector;
import com.smartchat.config.SmartChatProperties;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.model.output.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final SmartChatProperties properties;
    private final JdbcTemplate jdbcTemplate;

    @Async
    public void embedMessageAsync(UUID messageId, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        if (properties.gemini().apiKey() == null || properties.gemini().apiKey().isBlank()) {
            return;
        }
        try {
            float[] vector = generateEmbedding(text);
            if (vector == null) {
                return;
            }
            jdbcTemplate.update(
                    """
                    INSERT INTO message_embeddings (message_id, embedding)
                    VALUES (?, ?)
                    ON CONFLICT (message_id) DO UPDATE SET embedding = EXCLUDED.embedding
                    """,
                    messageId,
                    new PGvector(vector)
            );
        } catch (Exception ex) {
            log.warn("Failed to embed message {}: {}", messageId, ex.getMessage());
        }
    }

    public List<String> findSimilarUserMessages(UUID userId, String queryText, int limit) {
        if (properties.gemini().apiKey() == null || properties.gemini().apiKey().isBlank()) {
            return List.of();
        }
        float[] vector = generateEmbedding(queryText);
        if (vector == null) {
            return List.of();
        }
        return jdbcTemplate.query(
                """
                SELECT m.content
                FROM message_embeddings me
                JOIN messages m ON m.id = me.message_id
                WHERE m.sender_id = ?
                  AND m.content IS NOT NULL
                  AND m.content <> ''
                ORDER BY me.embedding <=> ?
                LIMIT ?
                """,
                (rs, rowNum) -> rs.getString("content"),
                userId,
                new PGvector(vector),
                limit
        );
    }

    private float[] generateEmbedding(String text) {
        try {
            GoogleAiEmbeddingModel model = GoogleAiEmbeddingModel.builder()
                    .apiKey(properties.gemini().apiKey())
                    .modelName(properties.gemini().embeddingModel())
                    .build();
            Response<Embedding> response = model.embed(text);
            return response.content().vector();
        } catch (Exception ex) {
            log.warn("Embedding generation failed: {}", ex.getMessage());
            return null;
        }
    }
}
