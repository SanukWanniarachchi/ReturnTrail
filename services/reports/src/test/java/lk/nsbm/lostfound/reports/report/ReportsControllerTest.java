package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.Principal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportsControllerTest {

    private static final String ACCOUNT_ID = "2729c1fa-2629-4245-ae83-2de39f12017a";
    private static final String PHOTO_1 = "2729c1fa-2629-4245-ae83-2de39f12017b";
    private static final String PHOTO_2 = "3cea7e63-92cd-4507-9887-710973a7d179";

    private MockMvc mockMvc;
    private ReportPersistenceService persistenceService;
    private PhotoUploadService photoUploadService;
    private PhotoStorageService photoStorageService;

    @BeforeEach
    void setUp() {
        persistenceService = mock(ReportPersistenceService.class);
        photoUploadService = mock(PhotoUploadService.class);
        photoStorageService = mock(PhotoStorageService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                new ReportsController(persistenceService, photoUploadService, photoStorageService))
                .setControllerAdvice(new ReportsUploadExceptionHandler())
                .build();
    }

    private String createJson(String reportType, String photoIds) {
        return """
                {
                    "itemName": "Black earbuds",
                    "reportType": "%s",
                    "category": "ELECTRONICS",
                    "campusLocation": "Student Centre",
                    "occurredAt": "2026-11-30T13:30:00+05:30",
                    "description": "Near the entrance",
                    "photoIds": [%s]
                }
                """.formatted(reportType, photoIds);
    }

    private Principal accountPrincipal() {
        return () -> ACCOUNT_ID;
    }

    @Test
    void acceptsLostReportWithoutPhotosAndReturnsCreatedSummary() throws Exception {
        when(persistenceService.createReport(any(Report.class), eq(List.of()), eq(ACCOUNT_ID)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("LOST", "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.itemName").value("Black earbuds"))
                .andExpect(jsonPath("$.reportType").value("LOST"))
                .andExpect(jsonPath("$.status").value("OPEN"));
        verify(persistenceService).createReport(any(Report.class), eq(List.of()), eq(ACCOUNT_ID));
    }

    @Test
    void acceptsFoundReportWithTwoDistinctPhotos() throws Exception {
        when(persistenceService.createReport(any(Report.class), eq(List.of(PHOTO_1, PHOTO_2)), eq(ACCOUNT_ID)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND", "\"" + PHOTO_1 + "\",\"" + PHOTO_2 + "\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportType").value("FOUND"));
    }

    @Test
    void rejectsRequestWithoutAuthenticatedAccount() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("LOST", "")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsFoundReportWithTooFewPhotos() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND", "\"" + PHOTO_1 + "\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsDuplicatePhotoIds() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("FOUND", "\"" + PHOTO_1 + "\",\"" + PHOTO_1 + "\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void rejectsInvalidRequiredFields() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("INVALID", "").replace("Black earbuds", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.itemName").exists())
                .andExpect(jsonPath("$.fieldErrors.reportType").exists());
    }

    @Test
    void returnsSharedErrorShapeForMalformedReportJson() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.request").exists());
    }

    @Test
    void rejectsPhotoIdsThatAreNotUuids() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .principal(accountPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson("LOST", "\"invalid-id\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.photoIds").exists());
    }

    @Test
    void listsPublicReportsUsingSearchAndTypeFilters() throws Exception {
        Report report = sampleReport("FOUND", "Black earbuds", "Student Centre");
        when(persistenceService.searchPublicReports("Student Centre", "FOUND"))
                .thenReturn(List.of(report));

        mockMvc.perform(get("/api/reports")
                        .param("q", "  Student Centre  ")
                        .param("reportType", "found"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(report.getId()))
                .andExpect(jsonPath("$[0].itemName").value("Black earbuds"))
                .andExpect(jsonPath("$[0].reportType").value("FOUND"))
                .andExpect(jsonPath("$[0].description").doesNotExist());
    }

    @Test
    void rejectsUnknownReportTypeFilter() throws Exception {
        mockMvc.perform(get("/api/reports").param("reportType", "RETURNED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reportType").exists());
    }

    @Test
    void listsOnlyCurrentAccountsReports() throws Exception {
        Report report = sampleReport("LOST", "Wallet", "Library");
        when(persistenceService.findReportsByOwner(ACCOUNT_ID)).thenReturn(List.of(report));

        mockMvc.perform(get("/api/reports/mine").principal(accountPrincipal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(report.getId()))
                .andExpect(jsonPath("$[0].itemName").value("Wallet"));
        verify(persistenceService).findReportsByOwner(ACCOUNT_ID);
    }

    @Test
    void requiresAuthenticationForMyReports() throws Exception {
        mockMvc.perform(get("/api/reports/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsReportDetailsWithViewablePhotoUrls() throws Exception {
        Report report = sampleReport("FOUND", "Black earbuds", "Student Centre");
        report.addPhoto(new ReportPhoto("owner-id", "photos/test.png"));
        when(persistenceService.findReportWithPhotos(report.getId())).thenReturn(java.util.Optional.of(report));

        mockMvc.perform(get("/api/reports/" + report.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Test description"))
                .andExpect(jsonPath("$.photos[0].id").value(report.getPhotos().getFirst().getId()))
                .andExpect(jsonPath("$.photos[0].url")
                        .value("/api/reports/photos/" + report.getPhotos().getFirst().getId()));
    }

    @Test
    void returnsNotFoundForUnknownReport() throws Exception {
        when(persistenceService.findReportWithPhotos("unknown"))
                .thenReturn(java.util.Optional.empty());

        mockMvc.perform(get("/api/reports/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private Report sampleReport(String type, String itemName, String location) {
        return new Report(ACCOUNT_ID, itemName, type, "ELECTRONICS", location,
                java.time.OffsetDateTime.parse("2026-11-30T13:30:00+05:30"), "Test description");
    }
}
