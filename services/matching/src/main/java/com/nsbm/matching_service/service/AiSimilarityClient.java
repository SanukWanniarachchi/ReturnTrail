package com.nsbm.matching_service.service;

import com.nsbm.matching_service.dto.MatchingContextResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Asks the AI similarity service (port 8084) how alike the item in the source report is to each candidate.
 * Returns a score from 0 to 100 per candidate report ID. If the service is switched off, unreachable or slow,
 * it returns an empty map and the caller falls back to the plain rule score, so matching never stops working.
 */
@Component
public class AiSimilarityClient {

    private static final Logger log = LoggerFactory.getLogger(AiSimilarityClient.class);
    /** The AI service accepts at most 50 candidates per request. */
    private static final int MAX_CANDIDATES = 50;

    private final boolean enabled;
    private final String serviceToken;
    private final RestClient restClient;

    public AiSimilarityClient(
            @Value("${ai.service.enabled:true}") boolean enabled,
            @Value("${ai.service.base-url:http://localhost:8084}") String baseUrl,
            @Value("${ai.service.token:${INTERNAL_SERVICE_TOKEN:}}") String serviceToken,
            @Value("${ai.service.timeout-seconds:25}") long timeoutSeconds) {

        this.enabled = enabled;
        this.serviceToken = serviceToken;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public Map<String, Double> score(
            MatchingContextResponse.Entry source,
            List<MatchingContextResponse.Entry> candidates) {

        Map<String, Double> scores = new HashMap<>();
        if (!enabled || candidates == null || candidates.isEmpty()) {
            return scores;
        }

        try {
            for (int from = 0; from < candidates.size(); from += MAX_CANDIDATES) {
                List<MatchingContextResponse.Entry> batch =
                        candidates.subList(from, Math.min(from + MAX_CANDIDATES, candidates.size()));

                Map<String, Object> body = Map.of(
                        "source", item(source),
                        "candidates", new ArrayList<>(batch.stream().map(AiSimilarityClient::item).toList()));

                List<Map<String, Object>> results = restClient.post()
                        .uri("/api/similarity")
                        .header("X-Internal-Service-Token", serviceToken)
                        .body(body)
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() { });

                if (results == null) {
                    return new HashMap<>();
                }
                for (Map<String, Object> result : results) {
                    scores.put((String) result.get("reportId"),
                            ((Number) result.get("similarityScore")).doubleValue());
                }
            }
            return scores;
        } catch (Exception e) {
            // The AI service is optional: say so once in the log and let the rule score decide.
            log.warn("AI similarity unavailable, using the rule score instead: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    private static Map<String, Object> item(MatchingContextResponse.Entry entry) {
        Map<String, Object> item = new HashMap<>();
        item.put("reportId", entry.id());
        item.put("itemName", entry.itemName() == null || entry.itemName().isBlank() ? "Unknown item" : entry.itemName());
        item.put("category", entry.category() == null || entry.category().isBlank() ? "OTHER" : entry.category());
        item.put("description", entry.description());
        return item;
    }
}
