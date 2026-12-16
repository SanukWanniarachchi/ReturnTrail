package com.nsbm.matching_service.controller;

import com.nsbm.matching_service.config.InternalServiceTokenVerifier;
import com.nsbm.matching_service.dto.InternalMatchResponse;
import com.nsbm.matching_service.service.MatchingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/internal/matches")
public class InternalMatchController {

    private final MatchingService matchingService;
    private final InternalServiceTokenVerifier tokenVerifier;

    public InternalMatchController(
            MatchingService matchingService,
            InternalServiceTokenVerifier tokenVerifier) {

        this.matchingService = matchingService;
        this.tokenVerifier = tokenVerifier;
    }

    @GetMapping("/{matchId}")
    public ResponseEntity<?> getInternalMatch(
            @PathVariable String matchId,
            @RequestHeader(
                    value = "X-Internal-Service-Token",
                    required = false
            ) String token) {

        if (!tokenVerifier.isValid(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "code", "UNAUTHORIZED",
                            "message", "Invalid internal service token.",
                            "fieldErrors", Map.of()
                    ));
        }

        try {
            InternalMatchResponse response =
                    matchingService.getInternalMatch(matchId);

            return ResponseEntity.ok(response);

        } catch (NoSuchElementException e) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "code", "NOT_FOUND",
                            "message", e.getMessage(),
                            "fieldErrors", Map.of()
                    ));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "code", "BAD_REQUEST",
                            "message", e.getMessage(),
                            "fieldErrors", Map.of()
                    ));
        }
    }
}