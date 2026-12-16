package com.nsbm.matching_service;

import com.nsbm.matching_service.service.PriorityScoringService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PriorityScoringServiceTest {

    private final PriorityScoringService service =
            new PriorityScoringService();

    @Test
    void testCalculatePriority() {

        double result = service.calculatePriority(
                90, 80, 70, 60
        );

        assertEquals(77.0, result, 0.001);
    }

    @Test
    void testCalculatePriorityWithZeroScores() {

        double result = service.calculatePriority(
                0, 0, 0, 0
        );

        assertEquals(0.0, result, 0.001);
    }

    @Test
    void testCalculatePriorityWithMaximumScores() {

        double result = service.calculatePriority(
                100, 100, 100, 100
        );

        assertEquals(100.0, result, 0.001);
    }
}