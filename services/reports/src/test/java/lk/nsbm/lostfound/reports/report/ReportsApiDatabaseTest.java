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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
