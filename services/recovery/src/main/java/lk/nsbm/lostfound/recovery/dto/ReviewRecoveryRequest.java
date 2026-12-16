package lk.nsbm.lostfound.recovery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRecoveryRequest(
        @NotNull(message = "ownershipVerified is required")
        Boolean ownershipVerified,

        @NotNull(message = "shareContact is required")
        Boolean shareContact,

        @Size(max = 50, message = "contactNumber must be at most 50 characters")
        String contactNumber
) {}
