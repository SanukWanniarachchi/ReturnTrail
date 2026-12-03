package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportPersistenceServiceTest {

    @Test
    void reportStoresOccurredAtAsUtcAndStartsOpen() {
        OffsetDateTime localTime = OffsetDateTime.parse("2026-11-30T13:30:00+05:30");
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", localTime, "Near the entrance");

        assertEquals(localTime.toInstant(), report.getOccurredAt());
        assertEquals("OPEN", report.getStatus());
        assertEquals(36, report.getId().length());
    }

    @Test
    void attachingPhotoSetsBothSidesOfAssociation() {
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        ReportPhoto photo = new ReportPhoto("owner-id", "local/test-photo.jpg");

        report.addPhoto(photo);

        assertSame(report, photo.getReport());
        assertEquals(1, report.getPhotos().size());
    }

    @Test
    void saveDelegatesToReportRepository() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        when(reports.save(report)).thenReturn(report);

        assertSame(report, service.save(report));
        verify(reports).save(report);
    }

    @Test
    void requireByIdReturnsTheStoredReport() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        when(reports.findById(report.getId())).thenReturn(Optional.of(report));

        assertSame(report, service.requireById(report.getId()));
    }
}
