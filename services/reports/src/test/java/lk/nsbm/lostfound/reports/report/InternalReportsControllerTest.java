package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InternalReportsControllerTest {

    private static final String TOKEN = "fictional-test-service-token";
    private static final String REPORT_ID = "a0123456-1234-4234-8234-123456789012";

    private MockMvc mockMvc;
    private ReportPersistenceService persistenceService;
    private ReportReturnService reportReturnService;

    @BeforeEach
    void setUp() {
        persistenceService = mock(ReportPersistenceService.class);
        reportReturnService = mock(ReportReturnService.class);
        InternalServiceTokenVerifier verifier = new InternalServiceTokenVerifier(TOKEN);
        mockMvc = MockMvcBuilders.standaloneSetup(new InternalReportsController(
                persistenceService, reportReturnService, verifier)).build();
    }

    @Test
    void rejectsMissingOrInvalidServiceAuthentication() throws Exception {
        mockMvc.perform(get("/internal/reports/" + REPORT_ID + "/matching-context"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(get("/internal/reports/" + REPORT_ID + "/matching-context")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, "wrong-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsMatchingContextWithSourceAndCandidates() throws Exception {
        Report source = report("LOST", "Wallet", "Library");
        Report candidate = report("FOUND", "Wallet", "Library");
        MatchingContextResponse context = MatchingContextResponse.from(source, List.of(candidate));
        when(persistenceService.findMatchingContext(source.getId())).thenReturn(Optional.of(context));

        mockMvc.perform(get("/internal/reports/" + source.getId() + "/matching-context")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source.id").value(source.getId()))
                .andExpect(jsonPath("$.source.ownerId").value(source.getOwnerId()))
                .andExpect(jsonPath("$.source.description").value(source.getDescription()))
                .andExpect(jsonPath("$.candidates[0].id").value(candidate.getId()))
                .andExpect(jsonPath("$.candidates[0].ownerId").value(candidate.getOwnerId()))
                .andExpect(jsonPath("$.candidates[0].description").value(candidate.getDescription()));
    }

    @Test
    void returnsNotFoundForUnknownMatchingSource() throws Exception {
        when(persistenceService.findMatchingContext(REPORT_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/internal/reports/" + REPORT_ID + "/matching-context")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    void closesReportsAndReturnsNoContent() throws Exception {
        String request = """
                {"recoveryId":"a0123456-1234-4234-8234-123456789012",
                 "lostReportId":"b0123456-1234-4234-8234-123456789012",
                 "foundReportId":"c0123456-1234-4234-8234-123456789012"}
                """;

        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNoContent());
        verify(reportReturnService).closeReports(
                "a0123456-1234-4234-8234-123456789012",
                "b0123456-1234-4234-8234-123456789012",
                "c0123456-1234-4234-8234-123456789012");
    }

    @Test
    void rejectsMalformedReturnRequest() throws Exception {
        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recoveryId\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.recoveryId").exists())
                .andExpect(jsonPath("$.fieldErrors.lostReportId").exists())
                .andExpect(jsonPath("$.fieldErrors.foundReportId").exists());
    }

    @Test
    void returnsSharedErrorShapeForInvalidJson() throws Exception {
        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.request").exists());
    }

    private Report report(String type, String name, String location) {
        return new Report(REPORT_ID, name, type, "OTHER", location,
                OffsetDateTime.parse("2026-12-01T10:00:00Z"), "Fictional test report");
    }
}
