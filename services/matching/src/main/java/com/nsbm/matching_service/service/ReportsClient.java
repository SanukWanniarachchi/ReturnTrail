package com.nsbm.matching_service.service;

import com.nsbm.matching_service.dto.MatchingContextResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ReportsClient {

    private final RestClient restClient;
    private final String serviceToken;

    public ReportsClient(
            @Value("${reports.service.base-url}") String baseUrl,
            @Value("${reports.service.token:}") String serviceToken) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();

        this.serviceToken = serviceToken;
    }

    public MatchingContextResponse getMatchingContext(String reportId) {

        return restClient.get()
                .uri("/internal/reports/{reportId}/matching-context", reportId)
                .header("X-Internal-Service-Token", serviceToken)
                .retrieve()
                .body(MatchingContextResponse.class);
    }
}