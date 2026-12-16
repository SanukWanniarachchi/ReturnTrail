package lk.nsbm.lostfound.recovery.controller;

import jakarta.validation.Valid;
import lk.nsbm.lostfound.recovery.dto.CreateRecoveryRequest;
import lk.nsbm.lostfound.recovery.dto.RecoveryResponse;
import lk.nsbm.lostfound.recovery.dto.ReviewRecoveryRequest;
import lk.nsbm.lostfound.recovery.service.RecoveryService;
import org.springframework.http.HttpHeaders;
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
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @Valid @RequestBody CreateRecoveryRequest request) {
        String bearerToken = extractBearerToken(authHeader);
        RecoveryResponse created = recoveryService.createRecoveryRequest(request, userId, bearerToken);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{recoveryId}/review")
    public ResponseEntity<RecoveryResponse> reviewRecoveryRequest(
            @AuthenticationPrincipal String userId,
            @PathVariable String recoveryId,
            @Valid @RequestBody ReviewRecoveryRequest request) {
        RecoveryResponse updated = recoveryService.reviewRecoveryRequest(recoveryId, request, userId);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{recoveryId}")
    public ResponseEntity<RecoveryResponse> getRecoveryById(
            @AuthenticationPrincipal String userId,
            @PathVariable String recoveryId) {
        RecoveryResponse response = recoveryService.getRecoveryById(recoveryId, userId);
        return ResponseEntity.ok(response);
    }

    private String extractBearerToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
}