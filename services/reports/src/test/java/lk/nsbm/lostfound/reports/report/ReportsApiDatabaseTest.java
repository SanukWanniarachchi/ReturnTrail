package lk.nsbm.lostfound.reports.report;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "REPORTS_TEST_DB_URL", matches = ".*returntrail_reports_test.*")
@Transactional
class ReportsApiDatabaseTest {

    private static final String INTERNAL_TEST_TOKEN = "fictional-internal-test-token";

    private static final Path TEMPORARY_STORAGE = Path.of(System.getProperty("java.io.tmpdir"),
            "returntrail-reports-it-" + UUID.randomUUID()).toAbsolutePath().normalize();

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportPhotoRepository reportPhotoRepository;

    @Autowired
    private ReportPersistenceService reportPersistenceService;

    @Autowired
    private ReportReturnService reportReturnService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @DynamicPropertySource
    static void configureTestDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("REPORTS_TEST_DB_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("REPORTS_TEST_DB_USERNAME"));
        properties.add("spring.datasource.password", () -> System.getenv("REPORTS_TEST_DB_PASSWORD"));
        properties.add("spring.flyway.enabled", () -> false);
        properties.add("reports.photo-storage-path", () -> TEMPORARY_STORAGE.toString());
        properties.add(InternalServiceTokenVerifier.TOKEN_PROPERTY, () -> INTERNAL_TEST_TOKEN);
    }

    @Test
    void uploadsPhotosAndCreatesReportAgainstOfficialSchema() throws Exception {
        String ownerId = insertFictionalUser();
        String imageData = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jXioAAAAASUVORK5CYII=";
        byte[] imageBytes = java.util.Base64.getDecoder().decode(imageData);

        String photo1Json = mockMvc.perform(multipart("/api/reports/photos")
                        .file(new MockMultipartFile("file", "first.png", "image/png", imageBytes))
                        .principal(() -> ownerId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.photoId").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String photo2Json = mockMvc.perform(multipart("/api/reports/photos")
                        .file(new MockMultipartFile("file", "second.png", "image/png", imageBytes))
                        .principal(() -> ownerId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String photo1Id = readJsonField(photo1Json, "photoId");
        String photo2Id = readJsonField(photo2Json, "photoId");
        String requestJson = """
                {
                  "itemName": "Fictional test umbrella",
                  "reportType": "FOUND",
                  "category": "OTHER",
                  "campusLocation": "Test campus lobby",
                  "occurredAt": "%s",
                  "description": "Temporary integration test data",
                  "photoIds": ["%s", "%s"]
                }
                """.formatted(OffsetDateTime.now().toString(), photo1Id, photo2Id);

        String reportJson = mockMvc.perform(post("/api/reports")
                        .principal(() -> ownerId)
                        .contentType("application/json")
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.itemName").value("Fictional test umbrella"))
                .andExpect(jsonPath("$.reportType").value("FOUND"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("OTHER"))
                .andReturn().getResponse().getContentAsString();

        String reportId = readJsonField(reportJson, "id");

        Thread.sleep(10);
        String lostReportJson = mockMvc.perform(post("/api/reports")
                        .principal(() -> ownerId)
                        .contentType("application/json")
                        .content("""
                                {
                                  "itemName": "Lost test wallet",
                                  "reportType": "LOST",
                                  "category": "PERSONAL_ITEMS",
                                  "campusLocation": "Test campus library",
                                  "occurredAt": "%s",
                                  "description": "Temporary feed search test data",
                                  "photoIds": []
                                }
                                """.formatted(OffsetDateTime.now().toString())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String lostReportId = readJsonField(lostReportJson, "id");

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(lostReportId))
                .andExpect(jsonPath("$[0].itemName").value("Lost test wallet"))
                .andExpect(jsonPath("$[1].id").value(reportId));
        mockMvc.perform(get("/api/reports").param("q", "umbrella").param("reportType", "FOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(reportId))
                .andExpect(jsonPath("$[1]").doesNotExist());
        mockMvc.perform(get("/api/reports").param("q", "campus library").param("reportType", "LOST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(lostReportId));
        mockMvc.perform(get("/api/reports/mine").principal(() -> ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(lostReportId))
                .andExpect(jsonPath("$[1].id").value(reportId));
        mockMvc.perform(get("/api/reports/mine"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/reports/" + reportId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Temporary integration test data"))
                .andExpect(jsonPath("$.photos.length()").value(2))
                .andExpect(jsonPath("$.photos[*].id").value(containsInAnyOrder(photo1Id, photo2Id)))
                .andExpect(jsonPath("$.photos[*].url").value(containsInAnyOrder(
                        "/api/reports/photos/" + photo1Id,
                        "/api/reports/photos/" + photo2Id)));
        byte[] downloadedImage = mockMvc.perform(get("/api/reports/photos/" + photo1Id))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(imageBytes, downloadedImage);
        mockMvc.perform(get("/api/reports/not-a-report"))
                .andExpect(status().isNotFound());

        entityManager.flush();
        entityManager.clear();

        Report savedReport = reportRepository.findById(reportId).orElseThrow();
        assertEquals(ownerId, savedReport.getOwnerId());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM report_photos WHERE report_id = ?", Integer.class, reportId));
        assertEquals(ownerId, reportPhotoRepository.findById(photo1Id).orElseThrow().getUploaderId());
        assertTrue(Files.isRegularFile(TEMPORARY_STORAGE.resolve(photo1Id + ".png")));
        assertTrue(Files.isRegularFile(TEMPORARY_STORAGE.resolve(photo2Id + ".png")));
    }

    @Test
    void matchingContextReturnsOnlyOpenOppositeTypeReportsFromOtherOwners() throws Exception {
        String sourceOwner = insertFictionalUser();
        String candidateOwner = insertFictionalUser();
        Report source = saveReport(sourceOwner, "LOST", "Fictional keys");
        Report candidate = saveReport(candidateOwner, "FOUND", "Fictional keys");
        Report sameOwner = saveReport(sourceOwner, "FOUND", "Same owner item");
        Report wrongType = saveReport(candidateOwner, "LOST", "Wrong type item");

        mockMvc.perform(get("/internal/reports/" + source.getId() + "/matching-context")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, INTERNAL_TEST_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source.id").value(source.getId()))
                .andExpect(jsonPath("$.source.ownerId").value(sourceOwner))
                .andExpect(jsonPath("$.candidates.length()").value(1))
                .andExpect(jsonPath("$.candidates[0].id").value(candidate.getId()))
                .andExpect(jsonPath("$.candidates[0].ownerId").value(candidateOwner))
                .andExpect(jsonPath("$.candidates[0].description").value(candidate.getDescription()));

        assertEquals("OPEN", sameOwner.getStatus());
        assertEquals("OPEN", wrongType.getStatus());
    }

    @Test
    void reportCreationRejectsPhotosUploadedByAnotherAccount() throws Exception {
        String uploaderId = insertFictionalUser();
        String differentOwnerId = insertFictionalUser();
        byte[] imageBytes = java.util.Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jXioAAAAASUVORK5CYII=");

        String firstPhotoJson = mockMvc.perform(multipart("/api/reports/photos")
                        .file(new MockMultipartFile("file", "owner-photo-1.png", "image/png", imageBytes))
                        .principal(() -> uploaderId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String secondPhotoJson = mockMvc.perform(multipart("/api/reports/photos")
                        .file(new MockMultipartFile("file", "owner-photo-2.png", "image/png", imageBytes))
                        .principal(() -> uploaderId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String requestJson = """
                {"itemName":"Fictional ownership test item","reportType":"FOUND",
                 "category":"OTHER","campusLocation":"Fictional campus location",
                 "occurredAt":"%s","description":"Fictional ownership test",
                 "photoIds":["%s","%s"]}
                """.formatted(OffsetDateTime.now(), readJsonField(firstPhotoJson, "photoId"),
                readJsonField(secondPhotoJson, "photoId"));

        mockMvc.perform(post("/api/reports")
                        .principal(() -> differentOwnerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertEquals(0, reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(differentOwnerId).size());
    }

    @Test
    void internalReturnClosesBothReportsAndAllowsSameRecoveryRetry() throws Exception {
        String owner = insertFictionalUser();
        Report lost = saveReport(owner, "LOST", "Fictional lost item");
        Report found = saveReport(insertFictionalUser(), "FOUND", "Fictional found item");
        String recoveryId = UUID.randomUUID().toString();
        String requestJson = returnRequest(recoveryId, lost.getId(), found.getId());

        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, INTERNAL_TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, INTERNAL_TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(requestJson))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertReturnedFor(recoveryId, lost.getId(), found.getId());

        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, INTERNAL_TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(returnRequest(UUID.randomUUID().toString(), lost.getId(), found.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void rejectedReturnPairDoesNotCloseItsStillOpenReport() throws Exception {
        String recoveryId = UUID.randomUUID().toString();
        Report alreadyReturned = saveReport(insertFictionalUser(), "LOST", "Already returned item");
        alreadyReturned.markReturnedForRecovery(recoveryId);
        reportPersistenceService.save(alreadyReturned);
        Report stillOpen = saveReport(insertFictionalUser(), "FOUND", "Still open item");

        mockMvc.perform(post("/internal/reports/return")
                        .header(InternalServiceTokenVerifier.HEADER_NAME, INTERNAL_TEST_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(returnRequest(UUID.randomUUID().toString(),
                                alreadyReturned.getId(), stillOpen.getId())))
                .andExpect(status().isConflict());

        entityManager.flush();
        entityManager.clear();
        Report unchanged = reportRepository.findById(stillOpen.getId()).orElseThrow();
        assertEquals("OPEN", unchanged.getStatus());
        assertNull(unchanged.getReturnRecoveryId());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void returnTransactionRollsBackBothStatusUpdatesTogether() {
        String lostOwner = insertFictionalUser();
        String foundOwner = insertFictionalUser();
        Report lost = saveReport(lostOwner, "LOST", "Rollback test lost item");
        Report found = saveReport(foundOwner, "FOUND", "Rollback test found item");

        try {
            assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactionManager)
                    .executeWithoutResult(transactionStatus -> {
                        reportReturnService.closeReports(UUID.randomUUID().toString(),
                                lost.getId(), found.getId());
                        throw new IllegalStateException("Fictional rollback check");
                    }));

            assertEquals("OPEN", reportRepository.findById(lost.getId()).orElseThrow().getStatus());
            assertEquals("OPEN", reportRepository.findById(found.getId()).orElseThrow().getStatus());
        } finally {
            jdbcTemplate.update("DELETE FROM reports WHERE id IN (?, ?)", lost.getId(), found.getId());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (?, ?)", lostOwner, foundOwner);
        }
    }

    @Test
    void rejectsInternalCallsWithoutServiceAuthentication() throws Exception {
        mockMvc.perform(get("/internal/reports/" + UUID.randomUUID() + "/matching-context"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @AfterAll
    static void cleanTemporaryImages() throws Exception {
        if (Files.exists(TEMPORARY_STORAGE)) {
            try (var paths = Files.walk(TEMPORARY_STORAGE)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private String insertFictionalUser() {
        String ownerId = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                INSERT INTO users (id, display_name, student_id, student_email, password_hash, terms_accepted)
                VALUES (?, ?, ?, ?, ?, 1)
                """, ownerId, "Fictional Reports Test", "TEST-" + ownerId.substring(0, 8),
                "reports-test-" + ownerId + "@example.invalid", "fictional-test-hash");
        return ownerId;
    }

    private Report saveReport(String ownerId, String reportType, String itemName) {
        return reportPersistenceService.save(new Report(ownerId, itemName, reportType, "OTHER",
                "Fictional test campus", OffsetDateTime.now(), "Fictional integration test data"));
    }

    private String returnRequest(String recoveryId, String lostReportId, String foundReportId) {
        return """
                {"recoveryId":"%s","lostReportId":"%s","foundReportId":"%s"}
                """.formatted(recoveryId, lostReportId, foundReportId);
    }

    private void assertReturnedFor(String recoveryId, String lostReportId, String foundReportId) {
        Report savedLost = reportRepository.findById(lostReportId).orElseThrow();
        Report savedFound = reportRepository.findById(foundReportId).orElseThrow();
        assertEquals("RETURNED", savedLost.getStatus());
        assertEquals("RETURNED", savedFound.getStatus());
        assertEquals(recoveryId, savedLost.getReturnRecoveryId());
        assertEquals(recoveryId, savedFound.getReturnRecoveryId());
    }

    private String readJsonField(String json, String fieldName) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\\"" + java.util.regex.Pattern.quote(fieldName) + "\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
                .matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("JSON response did not contain field " + fieldName + ": " + json);
        }
        return matcher.group(1);
    }
}
