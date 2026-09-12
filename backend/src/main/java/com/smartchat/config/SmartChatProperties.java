package com.smartchat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "smartchat")
public record SmartChatProperties(
        Jwt jwt,
        Gemini gemini,
        Firebase firebase,
        Cors cors
) {
    public record Jwt(String secret, long expirationMs) {}
    public record Gemini(String apiKey, String model, String embeddingModel) {}
    public record Firebase(String credentialsPath, String projectId, String databaseUrl) {}
    public record Cors(String allowedOrigins) {}
}
