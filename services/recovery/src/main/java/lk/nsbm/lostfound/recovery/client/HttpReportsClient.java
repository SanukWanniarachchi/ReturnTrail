package lk.nsbm.lostfound.recovery.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/** Calls POST /internal/reports/return with the shared service token. */
@Component
public class HttpReportsClient implements ReportsClient {

    private static final String TOKEN_HEADER = "X-Internal-Service-Token";

    private final RestClient restClient;
    private final String serviceToken;

    public HttpReportsClient(
            @Value("${services.reports.url:http://localhost:8081}") String reportsUrl,
            @Value("${INTERNAL_SERVICE_TOKEN:}") String serviceToken) {
        this.restClient = RestClient.builder().baseUrl(reportsUrl).build();
        this.serviceToken = serviceToken;
    }

    @Override
    public void closeReports(String recoveryId, String lostReportId, String foundReportId) {
        try {
            var response = restClient.post()
                    .uri("/internal/reports/return")
                    .header(TOKEN_HEADER, serviceToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReturnRequest(recoveryId, lostReportId, foundReportId))
                    .retrieve()
                    .toBodilessEntity();
            if (response.getStatusCode().value() != HttpStatus.NO_CONTENT.value()) {
                throw unavailable();
            }
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "One of these reports was already returned through another request");
            }
            throw unavailable();
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Reports could not be closed. Try again shortly.");
    }

    private record ReturnRequest(String recoveryId, String lostReportId, String foundReportId) {
    }
}
