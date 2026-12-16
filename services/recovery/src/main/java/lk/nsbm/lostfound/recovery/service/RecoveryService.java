package lk.nsbm.lostfound.recovery.service;

import lk.nsbm.lostfound.recovery.dto.CreateRecoveryRequest;
import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.dto.ReviewRecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryStatus;
import lk.nsbm.lostfound.recovery.repository.RecoveryRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecoveryService {

    private final RecoveryRequestRepository repository;
    private final RestClient matchingRestClient;
    private final String serviceToken;

    public RecoveryService(
            RecoveryRequestRepository repository,
            @Value("${services.matching.url:http://localhost:8082}") String matchingBaseUrl,
            @Value("${INTERNAL_SERVICE_TOKEN:}") String serviceToken
    ) {
        this.repository = repository;
        this.serviceToken = serviceToken;
        this.matchingRestClient = RestClient.builder()
                .baseUrl(matchingBaseUrl)
                .build();
    }

    public RecoveryResponse createRecoveryRequest(CreateRecoveryRequest request, String currentUserId, String bearerToken) {
        String matchId = request.matchId().trim();

        if (repository.existsByMatchId(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A recovery request already exists for matchId: " + matchId
            );
        }

        MatchDetails matchDetails = fetchMatchDetails(matchId, bearerToken);

        if (currentUserId == null || !currentUserId.equals(matchDetails.lostOwnerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the lost report owner can create a recovery request"
            );
        }

        RecoveryRequest entity = new RecoveryRequest();
        entity.setMatchId(matchId);
        entity.setLostReportId(matchDetails.lostReportId());
        entity.setFoundReportId(matchDetails.foundReportId());
        entity.setLostOwnerId(matchDetails.lostOwnerId());
        entity.setFoundOwnerId(matchDetails.foundOwnerId());
        entity.setOwnershipDetail(
                request.ownershipDetail() != null ? request.ownershipDetail().trim() : null
        );
        entity.setContactShared(false);
        entity.setContactNumber(null);
        entity.setStatus(RecoveryStatus.REQUESTED);

        RecoveryRequest saved = repository.save(entity);
        return buildVisibleResponse(saved, currentUserId);
    }

    public RecoveryResponse reviewRecoveryRequest(String recoveryId, ReviewRecoveryRequest request, String currentUserId) {
        RecoveryRequest entity = repository.findById(recoveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recovery request not found: " + recoveryId));

        if (currentUserId == null || !currentUserId.equals(entity.getFoundOwnerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the finder can review this recovery request"
            );
        }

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
        return buildVisibleResponse(updated, currentUserId);
    }

    public RecoveryResponse getRecoveryById(String recoveryId, String currentUserId) {
        RecoveryRequest entity = repository.findById(recoveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Recovery request not found: " + recoveryId));

        boolean isLostOwner = currentUserId != null && currentUserId.equals(entity.getLostOwnerId());
        boolean isFinder = currentUserId != null && currentUserId.equals(entity.getFoundOwnerId());

        if (!isLostOwner && !isFinder) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view this recovery request"
            );
        }

        return buildVisibleResponse(entity, currentUserId);
    }

    private MatchDetails fetchMatchDetails(String matchId, String bearerToken) {
        try {
            MatchDetails details = matchingRestClient.get()
                    .uri("/internal/matches/{matchId}", matchId)
                    .headers(headers -> {
                        // Matching's internal route only accepts our own services.
                        headers.set("X-Internal-Service-Token", serviceToken);
                        if (bearerToken != null && !bearerToken.isBlank()) {
                            headers.setBearerAuth(bearerToken);
                        }
                    })
                    .retrieve()
                    .body(MatchDetails.class);

            if (details == null
                    || isBlank(details.lostReportId())
                    || isBlank(details.foundReportId())
                    || isBlank(details.lostOwnerId())
                    || isBlank(details.foundOwnerId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Incomplete match details received from matching service for matchId: " + matchId
                );
            }
            return details;
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                    ex.getStatusCode(),
                    "Failed to fetch match details from matching service: " + ex.getResponseBodyAsString()
            );
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Matching service is unavailable"
            );
        }
    }

    private RecoveryResponse buildVisibleResponse(RecoveryRequest entity, String currentUserId) {
        RecoveryResponse base = RecoveryResponse.fromEntity(entity);
        boolean isLostOwner = currentUserId != null && currentUserId.equals(entity.getLostOwnerId());
        boolean isFinder = currentUserId != null && currentUserId.equals(entity.getFoundOwnerId());

        String visibleOwnershipDetail = isFinder ? base.ownershipDetail() : null;
        boolean canSeeContact = isLostOwner
                && Boolean.TRUE.equals(base.contactShared())
                && base.contactNumber() != null
                && !base.contactNumber().isBlank();
        String visibleContactNumber = canSeeContact ? base.contactNumber() : null;

        return new RecoveryResponse(
                base.recoveryId(),
                base.matchId(),
                visibleOwnershipDetail,
                base.ownershipVerified(),
                base.shareContact(),
                visibleContactNumber,
                base.contactShared(),
                base.status(),
                base.createdAt(),
                base.updatedAt()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record MatchDetails(
            String id,
            String lostReportId,
            String foundReportId,
            String lostOwnerId,
            String foundOwnerId
    ) {
    }
}