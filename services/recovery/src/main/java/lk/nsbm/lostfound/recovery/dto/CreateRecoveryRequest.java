
package lk.nsbm.lostfound.recovery.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRecoveryRequest(
        @NotBlank(message = "matchId is required")
        String matchId,

        @NotBlank(message = "ownershipDetail is required")
        @Size(max = 1000, message = "ownershipDetail must be at most 1000 characters")
        String ownershipDetail
) {}
