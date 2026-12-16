package lk.nsbm.lostfound.recovery.controller;

import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.service.HandoverService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recoveries")
public class HandoverController {

    private final HandoverService handoverService;

    public HandoverController(HandoverService handoverService) {
        this.handoverService = handoverService;
    }

    @PostMapping("/{recoveryId}/handover")
    public ResponseEntity<RecoveryResponse> confirmHandover(
            @AuthenticationPrincipal String userId,
            @PathVariable String recoveryId) {
        return ResponseEntity.ok(handoverService.confirmHandover(recoveryId, userId));
    }
}
