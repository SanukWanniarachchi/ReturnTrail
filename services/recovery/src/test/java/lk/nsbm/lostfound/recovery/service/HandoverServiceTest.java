package lk.nsbm.lostfound.recovery.service;

import lk.nsbm.lostfound.recovery.client.ReportsClient;
import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryStatus;
import lk.nsbm.lostfound.recovery.repository.RecoveryRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HandoverServiceTest {

    private final RecoveryRequestRepository repository = mock(RecoveryRequestRepository.class);
    private final ReportsClient reports = mock(ReportsClient.class);
    private final HandoverService service =
            new HandoverService(repository, reports, mock(RecoveryService.class));

    private RecoveryRequest recovery;

    @BeforeEach
    void setUp() {
        recovery = new RecoveryRequest();
        recovery.setRecoveryId("recovery-1");
        recovery.setLostReportId("lost-1");
        recovery.setFoundReportId("found-1");
        recovery.setLostOwnerId("owner");
        recovery.setFoundOwnerId("finder");
        recovery.setStatus(RecoveryStatus.VERIFIED);
        when(repository.findById("recovery-1")).thenReturn(Optional.of(recovery));
    }

    @Test
    void finderClosesBothReports() {
        service.confirmHandover("recovery-1", "finder");

        verify(reports).closeReports("recovery-1", "lost-1", "found-1");
        assertEquals(RecoveryStatus.RETURNED, recovery.getStatus());
    }

    @Test
    void onlyTheFinderCanConfirm() {
        assertStatus(HttpStatus.FORBIDDEN, "owner");
        verify(reports, never()).closeReports(any(), any(), any());
    }

    @Test
    void unverifiedRequestCannotBeHandedOver() {
        recovery.setStatus(RecoveryStatus.REQUESTED);

        assertStatus(HttpStatus.CONFLICT, "finder");
        verify(reports, never()).closeReports(any(), any(), any());
    }

    @Test
    void repeatingAfterReturnDoesNotCallReportsAgain() {
        recovery.setStatus(RecoveryStatus.RETURNED);

        service.confirmHandover("recovery-1", "finder");

        verify(reports, never()).closeReports(any(), any(), any());
    }

    @Test
    void staysVerifiedWhenReportsFails() {
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
                .when(reports).closeReports(any(), any(), any());

        assertStatus(HttpStatus.SERVICE_UNAVAILABLE, "finder");
        assertEquals(RecoveryStatus.VERIFIED, recovery.getStatus());
        verify(repository, never()).save(any());
    }

    private void assertStatus(HttpStatus expected, String userId) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.confirmHandover("recovery-1", userId));
        assertEquals(expected, error.getStatusCode());
    }
}
