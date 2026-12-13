package lk.nsbm.returntrail.matching.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.nsbm.returntrail.matching.config.GeminiConfig;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.util.List;
import java.util.Map;

@Component
public class GeminiEmbeddingClient {
    private final GeminiConfig config;
    private final RestClient client;

    public GeminiEmbeddingClient(GeminiConfig config) { this.config = config; var factory=new SimpleClientHttpRequestFactory(); factory.setConnectTimeout(5000); factory.setReadTimeout(15000); this.client=RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta").requestFactory(factory).build(); }

    public List<Double> embed(String text) {
        Map<String, Object> body = Map.of(
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "taskType", "SEMANTIC_SIMILARITY",
                "outputDimensionality", config.dimensions());
        JsonNode response;
        try { response = client.post()
                .uri("/models/{model}:embedContent", config.model())
                .header("x-goog-api-key", config.apiKey())
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class); }
        catch (Exception e) { throw new AiUnavailableException(); }
        JsonNode values = response == null ? null : response.path("embedding").path("values");
        if (values == null || !values.isArray() || values.isEmpty() || values.size() != config.dimensions())
            throw new AiUnavailableException();
        java.util.ArrayList<Double> vector = new java.util.ArrayList<>();
        values.forEach(value -> vector.add(value.asDouble()));
        return List.copyOf(vector);
    }
}
