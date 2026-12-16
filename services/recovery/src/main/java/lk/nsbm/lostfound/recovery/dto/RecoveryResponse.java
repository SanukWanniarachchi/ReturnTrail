package lk.nsbm.lostfound.recovery.dto;

import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import lk.nsbm.lostfound.recovery.model.RecoveryStatus;

import java.time.Instant;

public record RecoveryResponse(
        String recoveryId,
        String matchId,
        String ownershipDetail,
        Boolean ownershipVerified,
        Boolean shareContact,
        String contactNumber,
        Boolean contactShared,
        RecoveryStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static RecoveryResponse fromEntity(RecoveryRequest entity) {
        return new RecoveryResponse(
                entity.getRecoveryId(),
                entity.getMatchId(),
                entity.getOwnershipDetail(),
                entity.getOwnershipVerified(),
                entity.getShareContact(),
                entity.getContactNumber(),
                entity.getContactShared(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}