package lk.nsbm.lostfound.recovery.controller;

import jakarta.validation.Valid;
import lk.nsbm.lostfound.recovery.dto.CreateRecoveryRequest;
import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.dto.ReviewRecoveryRequest;
import lk.nsbm.lostfound.recovery.service.RecoveryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recoveries")
public class RecoveryController {

    private final RecoveryService recoveryService;

    public RecoveryController(RecoveryService recoveryService) {
        this.recoveryService = recoveryService;
    }

    @PostMapping
    public ResponseEntity<RecoveryResponse> createRecoveryRequest(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CreateRecoveryRequest request) {
        RecoveryResponse created = recoveryService.createRecoveryRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{recoveryId}/review")
    public ResponseEntity<RecoveryResponse> reviewRecoveryRequest(
            @AuthenticationPrincipal String userId,
            @PathVariable String recoveryId,
            @Valid @RequestBody ReviewRecoveryRequest request) {
        RecoveryResponse updated = recoveryService.reviewRecoveryRequest(recoveryId, request);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{recoveryId}")
    public ResponseEntity<RecoveryResponse> getRecoveryById(
            @AuthenticationPrincipal String userId,
            @PathVariable String recoveryId) {
        RecoveryResponse response = recoveryService.getRecoveryById(recoveryId);
        return ResponseEntity.ok(response);
    }
}