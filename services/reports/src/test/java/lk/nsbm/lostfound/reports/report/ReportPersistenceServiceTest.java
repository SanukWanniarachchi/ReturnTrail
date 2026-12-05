package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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

    @Test
    void createReportAttachesOwnedUnattachedPhotosAndSavesReport() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        String ownerId = "owner-id";
        Report report = new Report(ownerId, "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        ReportPhoto photo1 = new ReportPhoto("photo-1", ownerId, "photo-1.png");
        ReportPhoto photo2 = new ReportPhoto("photo-2", ownerId, "photo-2.png");
        when(photos.lockAllByIds(List.of("photo-1", "photo-2"))).thenReturn(List.of(photo1, photo2));
        when(reports.save(report)).thenReturn(report);

        assertSame(report, service.createReport(report, List.of("photo-1", "photo-2"), ownerId));

        assertEquals(2, report.getPhotos().size());
        assertSame(report, photo1.getReport());
        assertSame(report, photo2.getReport());
        verify(reports).save(report);
    }

    @Test
    void createReportRejectsPhotosUploadedByAnotherAccount() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        ReportPhoto photo = new ReportPhoto("photo-1", "someone-else", "photo-1.png");
        when(photos.lockAllByIds(List.of("photo-1"))).thenReturn(List.of(photo));

        org.junit.jupiter.api.Assertions.assertThrows(
                ReportPersistenceService.PhotoOwnershipException.class,
                () -> service.createReport(report, List.of("photo-1"), "owner-id"));
        verify(reports, never()).save(report);
    }

    @Test
    void createReportRejectsAlreadyAttachedPhotos() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        Report priorReport = new Report("owner-id", "Prior item", "FOUND", "OTHER",
                "Test location", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Prior test report");
        ReportPhoto photo = new ReportPhoto("photo-1", "owner-id", "photo-1.png");
        priorReport.addPhoto(photo);
        when(photos.lockAllByIds(List.of("photo-1"))).thenReturn(List.of(photo));

        org.junit.jupiter.api.Assertions.assertThrows(
                ReportPersistenceService.ReportPhotoAlreadyAttachedException.class,
                () -> service.createReport(report, List.of("photo-1"), "owner-id"));
        verify(reports, never()).save(report);
    }

    @Test
    void createReportRejectsUnknownPhotoIds() {
        ReportRepository reports = mock(ReportRepository.class);
        ReportPhotoRepository photos = mock(ReportPhotoRepository.class);
        ReportPersistenceService service = new ReportPersistenceService(reports, photos);
        Report report = new Report("owner-id", "Black earbuds", "FOUND", "ELECTRONICS",
                "Student Centre", OffsetDateTime.parse("2026-11-30T13:30:00Z"), "Near the entrance");
        when(photos.lockAllByIds(List.of("missing"))).thenReturn(List.of());

        org.junit.jupiter.api.Assertions.assertThrows(
                ReportPersistenceService.MissingReportPhotosException.class,
                () -> service.createReport(report, List.of("missing"), "owner-id"));
        verify(reports, never()).save(report);
    }
}
