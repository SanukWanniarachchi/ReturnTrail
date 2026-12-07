package com.nsbm.matching_service.controller;

import com.nsbm.matching_service.dto.MatchRequest;
import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.service.MatchingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    // Calculate Match
    @PostMapping("/calculate")
    public ResponseEntity<?> calculateMatch(
            @RequestBody MatchRequest request) {

        try {

            MatchingResult result = matchingService.createMatch(
                    request.getLostReportId(),
                    request.getFoundReportId(),
                    request.getLostItem(),
                    request.getFoundItem(),
                    request.getLostCategory(),
                    request.getFoundCategory(),
                    request.getLostDescription(),
                    request.getFoundDescription(),
                    request.getLostColour(),
                    request.getFoundColour(),
                    request.getLostLocation(),
                    request.getFoundLocation(),
                    request.getLostDate(),
                    request.getFoundDate(),
                    request.getUrgencyScore(),
                    request.getImportanceScore(),
                    request.getValueScore(),
                    request.getAgeScore()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(result);

        } catch (IllegalArgumentException e) {

            HttpStatus status = e.getMessage().contains("already exists")
                    ? HttpStatus.CONFLICT
                    : HttpStatus.BAD_REQUEST;

            return ResponseEntity.status(status).body(
                    Map.of("error", e.getMessage())
            );

        } catch (Exception e) {

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "An unexpected server error occurred."));
        }
    }

    // Get Ranked Matches
    @GetMapping("/ranked")
    public ResponseEntity<?> getRankedMatches() {

        try {

            List<MatchingResult> matches =
                    matchingService.getRankedMatches();

            return ResponseEntity.ok(matches);

        } catch (Exception e) {

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unable to retrieve matching results."));
        }
    }
}