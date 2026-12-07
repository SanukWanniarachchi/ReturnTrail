package com.nsbm.matching_service.service;

import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.repository.MatchingResultRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;
import java.time.LocalDate;

@Service
public class MatchingService {

    private final SimilarityScoringService similarityScoringService;
    private final PriorityScoringService priorityScoringService;
    private final MatchingResultRepository matchingResultRepository;

    public MatchingService(
            SimilarityScoringService similarityScoringService,
            PriorityScoringService priorityScoringService,
            MatchingResultRepository matchingResultRepository) {

        this.similarityScoringService = similarityScoringService;
        this.priorityScoringService = priorityScoringService;
        this.matchingResultRepository = matchingResultRepository;
    }

    public MatchingResult createMatch(
            String lostReportId,
            String foundReportId,
            String lostItem,
            String foundItem,
            String lostCategory,
            String foundCategory,
            String lostDescription,
            String foundDescription,
            String lostColour,
            String foundColour,
            String lostLocation,
            String foundLocation,
            LocalDate lostDate,
            LocalDate foundDate,
            double urgencyScore,
            double importanceScore,
            double valueScore,
            double ageScore) {

        // 1. Validate Report IDs
        if (lostReportId == null || lostReportId.isBlank()
                || foundReportId == null || foundReportId.isBlank()) {

            throw new IllegalArgumentException(
                    "Lost Report ID and Found Report ID are required."
            );
        }

        // 2. Prevent Duplicate Matches
        if (matchingResultRepository.existsByLostReportIdAndFoundReportId(
                lostReportId, foundReportId)) {

            throw new IllegalArgumentException(
                    "This match already exists."
            );
        }

        // 3. Validate Priority Scores
        validateScore(urgencyScore);
        validateScore(importanceScore);
        validateScore(valueScore);
        validateScore(ageScore);

        // 4. Calculate Similarity Score
        double similarityScore =
                similarityScoringService.calculateSimilarity(
                        lostItem,
                        foundItem,
                        lostCategory,
                        foundCategory,
                        lostDescription,
                        foundDescription,
                        lostColour,
                        foundColour,
                        lostLocation,
                        foundLocation,
                        lostDate,
                        foundDate
                );

        // 5. Calculate Priority Score
        double priorityScore =
                priorityScoringService.calculatePriority(
                        urgencyScore,
                        importanceScore,
                        valueScore,
                        ageScore
                );

        // 6. Calculate Final Match Score
        double finalScore =
                (similarityScore * 0.7)
                        + (priorityScore * 0.3);

        // 7. Determine Match Level
        String matchLevel;

        if (finalScore >= 80) {
            matchLevel = "HIGH";
        } else if (finalScore >= 60) {
            matchLevel = "MEDIUM";
        } else if (finalScore >= 40) {
            matchLevel = "LOW";
        } else {
            matchLevel = "WEAK";
        }

        // 8. Create Matching Result
        MatchingResult result = new MatchingResult();

        result.setId(UUID.randomUUID().toString());
        result.setLostReportId(lostReportId);
        result.setFoundReportId(foundReportId);

        result.setSimilarityScore(
                BigDecimal.valueOf(similarityScore)
        );

        result.setPriorityScore(
                BigDecimal.valueOf(priorityScore)
        );

        result.setFinalScore(
                BigDecimal.valueOf(finalScore)
        );

        result.setMatchLevel(matchLevel);

        // 9. Save Result to Database
        return matchingResultRepository.save(result);
    }

    // 10. Validate Score Range
    private void validateScore(double score) {

        if (!Double.isFinite(score) || score < 0 || score > 100) {

            throw new IllegalArgumentException(
                    "Scores must be between 0 and 100."
            );
        }
    }

    // 11. Retrieve Matches in Descending Order
    public List<MatchingResult> getRankedMatches() {

        return matchingResultRepository.findAllByOrderByFinalScoreDesc();
    }
}