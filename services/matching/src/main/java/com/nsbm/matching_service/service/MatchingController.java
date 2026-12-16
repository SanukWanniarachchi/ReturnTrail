package com.nsbm.matching_service.service;

import com.nsbm.matching_service.entity.MatchingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping("/calculate")
    public List<MatchingResult> calculateMatches(
            @RequestParam String reportId) {

        return matchingService.calculateMatches(reportId);
    }

    @GetMapping("/ranked")
    public List<MatchingResult> getRankedMatches() {
        return matchingService.getRankedMatches();
    }
}