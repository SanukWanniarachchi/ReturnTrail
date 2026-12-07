package lk.nsbm.lostfound.recovery.service;

import lk.nsbm.lostfound.recovery.dto.CreateRecoveryRequest;
import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.dto.ReviewRecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryStatus;
import lk.nsbm.lostfound.recovery.repository.RecoveryRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecoveryService {

    private final RecoveryRequestRepository repository;

    public RecoveryService(RecoveryRequestRepository repository) {
        this.repository = repository;
    }

    public RecoveryResponse createRecoveryRequest(CreateRecoveryRequest request) {
        RecoveryRequest entity = new RecoveryRequest();
        entity.setMatchId(request.matchId().trim());
        entity.setOwnershipDetail(request.ownershipDetail() != null ? request.ownershipDetail().trim() : null);
        entity.setContactShared(false);
        entity.setStatus(RecoveryStatus.REQUESTED);

        RecoveryRequest saved = repository.save(entity);
        return RecoveryResponse.fromEntity(saved);
    }

    public RecoveryResponse reviewRecoveryRequest(String recoveryId, ReviewRecoveryRequest request) {
        RecoveryRequest entity = repository.findById(recoveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recovery request not found: " + recoveryId));

        if (entity.getStatus() != RecoveryStatus.REQUESTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only requests in REQUESTED status can be reviewed. Current status: " + entity.getStatus());
        }

        boolean verified = Boolean.TRUE.equals(request.ownershipVerified());
        boolean wantsShareContact = Boolean.TRUE.equals(request.shareContact());
        String trimmedContact = request.contactNumber() != null ? request.contactNumber().trim() : null;

        if (verified && wantsShareContact && (trimmedContact == null || trimmedContact.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "contactNumber is required when ownershipVerified and shareContact are both true");
        }

        entity.setOwnershipVerified(verified);
        entity.setShareContact(wantsShareContact);

        if (!verified) {
            entity.setContactShared(false);
            entity.setContactNumber(null);
            entity.setStatus(RecoveryStatus.DECLINED);
        } else {
            entity.setStatus(RecoveryStatus.VERIFIED);
            if (wantsShareContact) {
                entity.setContactShared(true);
                entity.setContactNumber(trimmedContact);
            } else {
                entity.setContactShared(false);
                entity.setContactNumber(null);
            }
        }

        RecoveryRequest updated = repository.save(entity);
        return RecoveryResponse.fromEntity(updated);
    }

    public RecoveryResponse getRecoveryById(String recoveryId) {
        RecoveryRequest entity = repository.findById(recoveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recovery request not found: " + recoveryId));
        return RecoveryResponse.fromEntity(entity);
    }
}