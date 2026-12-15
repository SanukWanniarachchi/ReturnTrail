package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportReturnServiceTest {

    private static final String RECOVERY_ID = "a0123456-1234-4234-8234-123456789012";

    @Test
    void closesLostAndFoundReportsTogether() {
        ReportRepository repository = mock(ReportRepository.class);
        ReportReturnService service = new ReportReturnService(repository);
        Report lost = report("LOST");
        Report found = report("FOUND");
        when(repository.lockAllByIds(List.of(lost.getId(), found.getId())))
                .thenReturn(List.of(lost, found));

        service.closeReports(RECOVERY_ID, lost.getId(), found.getId());

        assertEquals("RETURNED", lost.getStatus());
        assertEquals("RETURNED", found.getStatus());
        assertEquals(RECOVERY_ID, lost.getReturnRecoveryId());
        assertEquals(RECOVERY_ID, found.getReturnRecoveryId());
        verify(repository).saveAll(List.of(lost, found));
    }

    @Test
    void repeatingTheSameRecoveryIsAnIdempotentNoOp() {
        ReportRepository repository = mock(ReportRepository.class);
        ReportReturnService service = new ReportReturnService(repository);
        Report lost = returnedReport("LOST", RECOVERY_ID);
        Report found = returnedReport("FOUND", RECOVERY_ID);
        when(repository.lockAllByIds(List.of(lost.getId(), found.getId())))
                .thenReturn(List.of(lost, found));

        service.closeReports(RECOVERY_ID, lost.getId(), found.getId());

        verify(repository, org.mockito.Mockito.never()).saveAll(List.of(lost, found));
    }

    @Test
    void anotherRecoveryCannotCloseReportsAlreadyReturned() {
        ReportRepository repository = mock(ReportRepository.class);
        ReportReturnService service = new ReportReturnService(repository);
        Report lost = returnedReport("LOST", RECOVERY_ID);
        Report found = returnedReport("FOUND", RECOVERY_ID);
        when(repository.lockAllByIds(List.of(lost.getId(), found.getId())))
                .thenReturn(List.of(lost, found));

        assertThrows(ReportReturnService.ReportsAlreadyReturnedException.class,
                () -> service.closeReports("b0123456-1234-4234-8234-123456789012",
                        lost.getId(), found.getId()));
    }

    @Test
    void doesNotChangeAnOpenReportWhenThePairIsAlreadyInConflict() {
        ReportRepository repository = mock(ReportRepository.class);
        ReportReturnService service = new ReportReturnService(repository);
        Report lost = returnedReport("LOST", RECOVERY_ID);
        Report found = report("FOUND");
        when(repository.lockAllByIds(List.of(lost.getId(), found.getId())))
                .thenReturn(List.of(lost, found));

        assertThrows(ReportReturnService.ReportsAlreadyReturnedException.class,
                () -> service.closeReports("b0123456-1234-4234-8234-123456789012",
                        lost.getId(), found.getId()));
        assertEquals("OPEN", found.getStatus());
    }

    @Test
    void rejectsReportsWithWrongTypes() {
        ReportRepository repository = mock(ReportRepository.class);
        ReportReturnService service = new ReportReturnService(repository);
        Report first = report("FOUND");
        Report second = report("LOST");
        when(repository.lockAllByIds(List.of(first.getId(), second.getId())))
                .thenReturn(List.of(first, second));

        assertThrows(ReportReturnService.InvalidReportPairException.class,
                () -> service.closeReports(RECOVERY_ID, first.getId(), second.getId()));
        assertEquals("OPEN", first.getStatus());
        assertEquals("OPEN", second.getStatus());
    }

    private Report report(String type) {
        return new Report("owner-id", "Test item", type, "OTHER", "Test location",
                OffsetDateTime.parse("2026-12-01T10:00:00Z"), "Fictional test report");
    }

    private Report returnedReport(String type, String recoveryId) {
        Report report = report(type);
        report.markReturnedForRecovery(recoveryId);
        return report;
    }
}
