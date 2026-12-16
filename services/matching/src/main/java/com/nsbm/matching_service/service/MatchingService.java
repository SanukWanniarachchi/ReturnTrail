package com.nsbm.matching_service.service;

import com.nsbm.matching_service.dto.MatchingContextResponse;
import com.nsbm.matching_service.dto.InternalMatchResponse;
import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.repository.MatchingResultRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class MatchingService {

    private final ReportsClient reportsClient;
    private final MatchingResultRepository matchingResultRepository;
    private final AiSimilarityClient aiSimilarityClient;

    public MatchingService(
            ReportsClient reportsClient,
            MatchingResultRepository matchingResultRepository,
            AiSimilarityClient aiSimilarityClient) {

        this.reportsClient = reportsClient;
        this.matchingResultRepository = matchingResultRepository;
        this.aiSimilarityClient = aiSimilarityClient;
    }

    public List<MatchingResult> calculateMatches(String reportId) {

        if (reportId == null || reportId.isBlank()) {
            throw new IllegalArgumentException("Report ID is required.");
        }

        MatchingContextResponse context =
                reportsClient.getMatchingContext(reportId);

        return calculateMatchesFromContext(context);
    }

    public List<MatchingResult> calculateMatchesForOwner(
            String reportId,
            String userId) {

        if (reportId == null || reportId.isBlank()) {
            throw new IllegalArgumentException("Report ID is required.");
        }

        MatchingContextResponse context =
                reportsClient.getMatchingContext(reportId);

        if (context == null || context.source() == null) {
            throw new IllegalArgumentException("Report not found.");
        }

        if (userId == null
                || userId.isBlank()
                || !userId.equals(context.source().ownerId())) {

            throw new SecurityException(
                    "You are not authorized to view this report's matches."
            );
        }

        return calculateMatchesFromContext(context);
    }

    private List<MatchingResult> calculateMatchesFromContext(
            MatchingContextResponse context) {

        if (context == null || context.source() == null) {
            throw new IllegalArgumentException("Report not found.");
        }

        MatchingContextResponse.Entry source = context.source();

        if (!"OPEN".equalsIgnoreCase(source.status())) {
            return List.of();
        }

        if (!"LOST".equalsIgnoreCase(source.reportType())
                && !"FOUND".equalsIgnoreCase(source.reportType())) {

            throw new IllegalArgumentException("Invalid report type.");
        }

        if (context.candidates() == null) {
            return List.of();
        }

        List<MatchingResult> results = new ArrayList<>();

        // One AI call for all eligible candidates; an empty map means "AI unavailable", so rules decide.
        Map<String, Double> aiScores = aiScoresFor(source, context.candidates());

        for (MatchingContextResponse.Entry candidate : context.candidates()) {

            if (candidate == null || candidate.id() == null) {
                continue;
            }

            if (!"OPEN".equalsIgnoreCase(candidate.status())) {
                continue;
            }

            if (candidate.ownerId() != null
                    && candidate.ownerId().equals(source.ownerId())) {
                continue;
            }

            String sourceType =
                    source.reportType().toUpperCase(Locale.ROOT);

            String candidateType = candidate.reportType() == null
                    ? ""
                    : candidate.reportType().toUpperCase(Locale.ROOT);

            if (sourceType.equals(candidateType)) {
                continue;
            }

            String lostReportId;
            String foundReportId;

            if ("LOST".equals(sourceType)
                    && "FOUND".equals(candidateType)) {

                lostReportId = source.id();
                foundReportId = candidate.id();

            } else if ("FOUND".equals(sourceType)
                    && "LOST".equals(candidateType)) {

                lostReportId = candidate.id();
                foundReportId = source.id();

            } else {
                continue;
            }

            MatchingResult result = calculateAndSave(
                    lostReportId,
                    foundReportId,
                    source,
                    candidate,
                    aiScores.get(candidate.id())
            );

            if (result != null) {
                results.add(result);
            }
        }

        results.sort(
                Comparator.comparing(MatchingResult::getFinalScore)
                        .reversed()
        );

        return results;
    }

    // Asks the AI service about the candidates that can actually be matched (open, other owner, opposite type)
    private Map<String, Double> aiScoresFor(
            MatchingContextResponse.Entry source,
            List<MatchingContextResponse.Entry> candidates) {

        if (aiSimilarityClient == null) {
            return Map.of();
        }

        List<MatchingContextResponse.Entry> eligible = new ArrayList<>();
        for (MatchingContextResponse.Entry candidate : candidates) {
            if (candidate == null || candidate.id() == null
                    || !"OPEN".equalsIgnoreCase(candidate.status())
                    || candidate.reportType() == null
                    || candidate.reportType().equalsIgnoreCase(source.reportType())
                    || (candidate.ownerId() != null && candidate.ownerId().equals(source.ownerId()))) {
                continue;
            }
            eligible.add(candidate);
        }
        return aiSimilarityClient.score(source, eligible);
    }

    // Calculate scores and save matching result.
    // aiSimilarity (0-100) replaces the 50 category points when the AI service answered; null means rules only.
    private MatchingResult calculateAndSave(
            String lostReportId,
            String foundReportId,
            MatchingContextResponse.Entry first,
            MatchingContextResponse.Entry second,
            Double aiSimilarity) {

        MatchingContextResponse.Entry lost =
                "LOST".equalsIgnoreCase(first.reportType())
                        ? first : second;

        MatchingContextResponse.Entry found =
                "FOUND".equalsIgnoreCase(first.reportType())
                        ? first : second;

        // Item score: 50 marks. AI similarity of the item names and descriptions when available,
        // otherwise 50 for the same category.
        double categoryScore = aiSimilarity != null
                ? aiSimilarity / 100.0 * 50
                : (sameText(lost.category(), found.category()) ? 50 : 0);

        // Location score: 30 marks
        double locationScore =
                sameText(lost.campusLocation(), found.campusLocation()) ? 30 : 0;

        // Time score: 20 marks
        double timeScore = 0;

        Instant lostTime = lost.occurredAt();
        Instant foundTime = found.occurredAt();

        if (lostTime != null && foundTime != null) {

            Duration difference =
                    Duration.between(lostTime, foundTime).abs();

            if (difference.compareTo(Duration.ofHours(24)) <= 0) {
                timeScore = 20;
            }
        }

        double finalScore =
                categoryScore + locationScore + timeScore;

        if (aiSimilarity != null) {
            // The API reports whole numbers 0-100
            finalScore = Math.round(finalScore);
            categoryScore = Math.round(categoryScore * 10) / 10.0;
        }

        var existing = matchingResultRepository
                .findByLostReportIdAndFoundReportId(
                        lostReportId,
                        foundReportId
                );

        if (finalScore < 50) {
            existing.ifPresent(matchingResultRepository::delete);
            return null;
        }

        // Reuse existing match ID if the pair already exists
        MatchingResult result = existing.orElseGet(() -> {

            MatchingResult newResult = new MatchingResult();

            newResult.setId(UUID.randomUUID().toString());
            newResult.setLostReportId(lostReportId);
            newResult.setFoundReportId(foundReportId);

            return newResult;
        });

        result.setCategoryScore(BigDecimal.valueOf(categoryScore));
        result.setLocationScore(BigDecimal.valueOf(locationScore));
        result.setTimeScore(BigDecimal.valueOf(timeScore));

        result.setSimilarityScore(BigDecimal.valueOf(finalScore));

        // Retained for existing database compatibility
        result.setPriorityScore(BigDecimal.ZERO);

        result.setFinalScore(BigDecimal.valueOf(finalScore));
        result.setMatchLevel(determineMatchLevel(finalScore));

        return matchingResultRepository.save(result);
    }

    // Compare text values without case sensitivity
    private boolean sameText(String first, String second) {

        return first != null
                && second != null
                && !first.isBlank()
                && !second.isBlank()
                && first.trim().equalsIgnoreCase(second.trim());
    }

    // Determine match level
    private String determineMatchLevel(double score) {

        if (score >= 80) {
            return "HIGH";
        } else if (score >= 60) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }

    // Retrieve ranked matches
    public List<MatchingResult> getRankedMatches() {

        return matchingResultRepository
                .findAllByOrderByFinalScoreDesc();
    }

    // Retrieve match details for the Recovery Service
    public InternalMatchResponse getInternalMatch(String matchId) {

        if (matchId == null || matchId.isBlank()) {
            throw new IllegalArgumentException("Match ID is required.");
        }

        MatchingResult match = matchingResultRepository.findById(matchId)
                .orElseThrow(() ->
                        new NoSuchElementException("Match not found.")
                );

        MatchingContextResponse lostContext =
                reportsClient.getMatchingContext(match.getLostReportId());

        MatchingContextResponse foundContext =
                reportsClient.getMatchingContext(match.getFoundReportId());

        if (lostContext == null || lostContext.source() == null
                || foundContext == null || foundContext.source() == null) {

            throw new NoSuchElementException("Report details not found.");
        }

        return new InternalMatchResponse(
                match.getId(),
                match.getLostReportId(),
                match.getFoundReportId(),
                lostContext.source().ownerId(),
                foundContext.source().ownerId()
        );
    }
}