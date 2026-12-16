package lk.nsbm.returntrail.matching.config;

import org.springframework.boot.context.properties.ConfigurationProperties;


@ConfigurationProperties(prefix = "gemini")
public record GeminiConfig(String apiKey, String model, int dimensions) {
    public GeminiConfig {
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("GEMINI_API_KEY must be set");
        if (model == null || model.isBlank()) throw new IllegalStateException("GEMINI_EMBEDDING_MODEL must be set");
        if (dimensions < 1) throw new IllegalStateException("GEMINI_EMBEDDING_DIMENSIONS must be at least 1");
    }
}
