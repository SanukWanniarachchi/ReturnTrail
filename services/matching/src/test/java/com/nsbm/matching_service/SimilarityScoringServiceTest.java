package com.nsbm.matching_service;

import com.nsbm.matching_service.service.SimilarityScoringService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimilarityScoringServiceTest {

    private final SimilarityScoringService scoringService =
            new SimilarityScoringService();

    @Test
    void testExactItemNameMatch() {

        double result = scoringService.calculateSimilarity(
                "iPhone 12", "iPhone 12",
                null, null,
                null, null,
                null, null,
                null, null,
                null, null
        );

        assertEquals(100.0, result);
    }

    @Test
    void testPartialItemNameMatch() {

        double result = scoringService.calculateSimilarity(
                "iPhone 12", "iPhone",
                null, null,
                null, null,
                null, null,
                null, null,
                null, null
        );

        assertEquals(75.0, result);
    }

    @Test
    void testDifferentItemNames() {

        double result = scoringService.calculateSimilarity(
                "iPhone", "Samsung",
                null, null,
                null, null,
                null, null,
                null, null,
                null, null
        );

        assertEquals(0.0, result);
    }

    @Test
    void testCaseInsensitiveMatching() {

        double result = scoringService.calculateSimilarity(
                "IPHONE", "iphone",
                null, null,
                null, null,
                null, null,
                null, null,
                null, null
        );

        assertEquals(100.0, result);
    }

    @Test
    void testDateMatching() {

        double result = scoringService.calculateSimilarity(
                null, null,
                null, null,
                null, null,
                null, null,
                null, null,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 1)
        );

        assertEquals(100.0, result);
    }

    @Test
    void testNoAvailableInformation() {

        double result = scoringService.calculateSimilarity(
                null, null,
                null, null,
                null, null,
                null, null,
                null, null,
                null, null
        );

        assertEquals(0.0, result);
    }
}