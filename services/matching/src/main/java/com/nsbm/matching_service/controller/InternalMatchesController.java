package com.nsbm.matching_service.controller;

import com.nsbm.matching_service.dto.MatchingContextResponse;
import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.repository.MatchingResultRepository;
import com.nsbm.matching_service.service.ReportsClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Internal lookup used by the Recovery service: GET /internal/matches/{matchId}.
 * Returns the match, both report IDs and both owner IDs so Recovery can
 * authorize the contact request. Owners are read from Reports, which owns them.
 */
@RestController
@RequestMapping("/internal/matches")
public class InternalMatchesController {

    private final MatchingResultRepository repository;
    private final ReportsClient reportsClient;

    public InternalMatchesController(MatchingResultRepository repository, ReportsClient reportsClient) {
        this.repository = repository;
        this.reportsClient = reportsClient;
    }

    public record InternalMatchResponse(
            String id,
            String lostReportId,
            String foundReportId,
            String lostOwnerId,
            String foundOwnerId
    ) {
    }

    @GetMapping("/{matchId}")
    public InternalMatchResponse getMatch(@PathVariable String matchId) {
        MatchingResult match = repository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));

        MatchingContextResponse context = reportsClient.getMatchingContext(match.getLostReportId());

        if (context == null || context.source() == null || context.source().ownerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reports returned no owner for the lost report");
        }

        String foundOwnerId = context.candidates() == null ? null : context.candidates().stream()
                .filter(entry -> match.getFoundReportId().equals(entry.id()))
                .map(MatchingContextResponse.Entry::ownerId)
                .findFirst()
                .orElse(null);

        if (foundOwnerId == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The found report is no longer open or available for this match");
        }

        return new InternalMatchResponse(
                match.getId(),
                match.getLostReportId(),
                match.getFoundReportId(),
                context.source().ownerId(),
                foundOwnerId
        );
    }
}
