package com.nsbm.matching_service.controller;

import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.service.MatchingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping
    public ResponseEntity<?> getMatches(
            @RequestParam String reportId,
            Authentication authentication) {

        try {
            List<MatchingResult> matches =
                    matchingService.calculateMatchesForOwner(
                            reportId,
                            authentication.getName()
                    );

            List<Map<String, Object>> response = matches.stream()
                    .map(match -> Map.<String, Object>of(
                            "id", match.getId(),
                            "lostReportId", match.getLostReportId(),
                            "foundReportId", match.getFoundReportId(),
                            "score", match.getFinalScore().intValue()
                    ))
                    .toList();

            return ResponseEntity.ok(response);

        } catch (SecurityException e) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "code", "FORBIDDEN",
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

        } catch (Exception e) {

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "code", "INTERNAL_SERVER_ERROR",
                            "message", "Unable to retrieve matching results.",
                            "fieldErrors", Map.of()
                    ));
        }
    }
}