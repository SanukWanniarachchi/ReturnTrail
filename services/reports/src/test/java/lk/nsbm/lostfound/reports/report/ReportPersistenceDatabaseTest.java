package lk.nsbm.lostfound.reports.report;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@EnabledIfEnvironmentVariable(named = "REPORTS_TEST_DB_URL", matches = ".*returntrail_reports_test.*")
@Transactional
class ReportPersistenceDatabaseTest {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportPhotoRepository reportPhotoRepository;

    @Autowired
    private ReportPersistenceService reportPersistenceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void configureTestDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("REPORTS_TEST_DB_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("REPORTS_TEST_DB_USERNAME"));
        properties.add("spring.datasource.password", () -> System.getenv("REPORTS_TEST_DB_PASSWORD"));
        properties.add("spring.flyway.enabled", () -> false);
    }

    @Test
    void persistsReportAndItsPhotoAndReadsThemBackThroughRepositories() {
        String ownerId = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                INSERT INTO users (id, display_name, student_id, student_email, password_hash, terms_accepted)
                VALUES (?, ?, ?, ?, ?, 1)
                """, ownerId, "Test Student", "TEST-" + ownerId.substring(0, 8),
                "test-" + ownerId + "@example.invalid", "fictional-test-hash");

        OffsetDateTime occurredAt = OffsetDateTime.parse("2026-11-30T13:30:00+05:30");
        Report report = new Report(ownerId, "Test earbuds", "FOUND", "ELECTRONICS",
                "Test location", occurredAt, "Fictional persistence test item");
        ReportPhoto photo = new ReportPhoto(ownerId, "test-only/fictional-photo.jpg");
        report.addPhoto(photo);
        ReportPhoto unattachedPhoto = new ReportPhoto(ownerId, "test-only/unattached-photo.jpg");

        Report savedReport = reportPersistenceService.save(report);
        ReportPhoto savedUnattachedPhoto = reportPersistenceService.savePhoto(unattachedPhoto);
        entityManager.flush();
        entityManager.clear();

        Report loadedReport = reportPersistenceService.requireById(savedReport.getId());
        List<ReportPhoto> loadedPhotos = reportPhotoRepository.findAllByIdIn(List.of(photo.getId()));
        List<ReportPhoto> photosFromService = reportPersistenceService.findPhotos(
                List.of(photo.getId(), savedUnattachedPhoto.getId()));
        List<ReportPhoto> unattachedPhotoFromRepository = reportPhotoRepository
                .findAllByIdIn(List.of(savedUnattachedPhoto.getId()));

        assertEquals(36, savedReport.getId().length());
        assertEquals("Test earbuds", loadedReport.getItemName());
        assertEquals(occurredAt.toInstant(), loadedReport.getOccurredAt());
        assertEquals("OPEN", loadedReport.getStatus());
        assertEquals(1, loadedReport.getPhotos().size());
        assertEquals(1, loadedPhotos.size());
        assertEquals(ownerId, loadedPhotos.getFirst().getUploaderId());
        assertEquals(savedReport.getId(), loadedPhotos.getFirst().getReport().getId());
        assertEquals(2, photosFromService.size());
        assertEquals(1, unattachedPhotoFromRepository.size());
        assertNull(unattachedPhotoFromRepository.getFirst().getReport());
        assertNotNull(loadedReport.getCreatedAt());
        assertTrue(reportRepository.existsById(savedReport.getId()));
    }
}
