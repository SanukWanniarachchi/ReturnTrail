package lk.nsbm.lostfound.recovery.service;

import lk.nsbm.lostfound.recovery.client.ReportsClient;
import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryStatus;
import lk.nsbm.lostfound.recovery.repository.RecoveryRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The last step of a recovery: the finder confirms that the item changed hands. */
@Service
public class HandoverService {

    private final RecoveryRequestRepository repository;
    private final ReportsClient reportsClient;
    private final RecoveryService recoveryService;

    public HandoverService(RecoveryRequestRepository repository,
                           ReportsClient reportsClient,
                           RecoveryService recoveryService) {
        this.repository = repository;
        this.reportsClient = reportsClient;
        this.recoveryService = recoveryService;
    }

    public RecoveryResponse confirmHandover(String recoveryId, String currentUserId) {
        RecoveryRequest recovery = repository.findById(recoveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recovery request not found"));

        if (currentUserId == null || !currentUserId.equals(recovery.getFoundOwnerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the finder can confirm the handover");
        }

        // Confirming a finished recovery again gives the same result.
        if (recovery.getStatus() != RecoveryStatus.RETURNED) {
            if (recovery.getStatus() != RecoveryStatus.VERIFIED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only a verified request can be handed over. Current status: " + recovery.getStatus());
            }
            // Throws if Reports cannot confirm, which leaves the request VERIFIED for a retry.
            reportsClient.closeReports(
                    recovery.getRecoveryId(), recovery.getLostReportId(), recovery.getFoundReportId());
            recovery.setStatus(RecoveryStatus.RETURNED);
            repository.save(recovery);
        }

        return recoveryService.getRecoveryById(recoveryId, currentUserId);
    }
}
