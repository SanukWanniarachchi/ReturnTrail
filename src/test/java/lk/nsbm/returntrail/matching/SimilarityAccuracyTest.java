package lk.nsbm.returntrail.matching;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/** Offline checks of the accuracy harness itself (no Gemini needed). */
class SimilarityAccuracyTest {

    @Test void datasetHasTenSameAndTenDifferentPairs() {
        assertEquals(20, AccuracyEvaluator.PAIRS.size());
        assertEquals(10, AccuracyEvaluator.PAIRS.stream().filter(AccuracyEvaluator.Pair::same).count());
    }

    @Test void textBaselinesMissEveryReworded() {
        // no "same" pair shares an identical item name, so exact matching only gets the 10 different pairs right
        assertEquals(10, AccuracyEvaluator.textBaseline(AccuracyEvaluator.EXACT));
        assertTrue(AccuracyEvaluator.textBaseline(AccuracyEvaluator.CONTAINS) <= 11);
    }

    @Test void separableCosinesGiveFullAccuracyAndSensibleBounds() {
        var cos = new ArrayList<Double>();
        for (int i = 0; i < 10; i++) cos.add(0.80 + i * 0.01); // same pairs
        for (int i = 0; i < 10; i++) cos.add(0.40 + i * 0.01); // different pairs
        var r = AccuracyEvaluator.evaluate(cos);
        assertTrue(r.separable());
        assertEquals(20, r.bestCorrect());
        assertEquals(0.49, r.floor(), 1e-9);
        assertEquals(0.845, r.ceiling(), 1e-9);
        assertTrue(r.floor() < r.ceiling());
    }

    @Test void overlappingCosinesFallBackToGroupMeans() {
        var cos = new ArrayList<Double>();
        for (int i = 0; i < 10; i++) cos.add(0.60 + i * 0.02); // same: 0.60..0.78
        for (int i = 0; i < 10; i++) cos.add(0.50 + i * 0.02); // different: 0.50..0.68
        var r = AccuracyEvaluator.evaluate(cos);
        assertFalse(r.separable());
        assertTrue(r.bestCorrect() < 20);
        assertEquals(0.59, r.floor(), 1e-9);
        assertEquals(0.69, r.ceiling(), 1e-9);
    }
}
