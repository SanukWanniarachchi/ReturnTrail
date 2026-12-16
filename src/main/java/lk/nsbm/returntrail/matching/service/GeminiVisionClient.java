package lk.nsbm.returntrail.matching.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.nsbm.returntrail.matching.config.GeminiConfig;
import lk.nsbm.returntrail.matching.dto.SimilarityRequest.Photo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Asks a Gemini vision model to describe a report photo in words. The description is then embedded with the
 * normal text model, so photos and text are compared in the same vector space.
 * Photo matching is off when GEMINI_VISION_MODEL is not set.
 */
@Component
public class GeminiVisionClient {
    static final String PROMPT = """
            This photo shows an item from a lost-and-found report. In one or two short sentences, describe only the \
            item: what kind of object it is, its colours, brand, material, and any distinctive marks, stickers, \
            damage or text on it. Do not describe the background or the person holding it.""";
    /** Long answers add noise to the embedding; one or two sentences is plenty. */
    static final int MAX_DESCRIPTION_CHARS = 500;

    private final GeminiConfig config;
    private final String model;
    private final RestClient client;

    public GeminiVisionClient(GeminiConfig config, @Value("${gemini.vision-model:}") String model) {
        this.config = config;
        this.model = model == null ? "" : model.trim();
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000); // describing an image is slower than embedding text
        this.client = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta").requestFactory(factory).build();
    }

    public boolean enabled() { return !model.isEmpty(); }

    public String describe(Photo photo) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(
                        Map.of("text", PROMPT),
                        Map.of("inline_data", Map.of("mime_type", photo.mimeType(), "data", photo.data()))))),
                "generationConfig", Map.of("temperature", 0));
        JsonNode response;
        try {
            response = client.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", config.apiKey())
                    .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        } catch (Exception e) { throw new AiUnavailableException(); }
        String text = response == null ? "" : response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        text = text.replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) throw new AiUnavailableException();
        return text.length() > MAX_DESCRIPTION_CHARS ? text.substring(0, MAX_DESCRIPTION_CHARS) : text;
    }
}
