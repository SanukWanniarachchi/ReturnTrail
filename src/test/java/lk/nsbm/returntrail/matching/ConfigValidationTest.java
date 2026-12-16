package lk.nsbm.returntrail.matching;

import lk.nsbm.returntrail.matching.config.GeminiConfig;
import lk.nsbm.returntrail.matching.security.InternalTokenFilter;
import lk.nsbm.returntrail.matching.service.EmbeddingService;
import lk.nsbm.returntrail.matching.service.MatchingService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


class ConfigValidationTest {

    @Test void floorMustBeBelowCeiling() {
        assertThrows(IllegalStateException.class, () -> new MatchingService(null, null, 0.8, 0.25));
        assertThrows(IllegalStateException.class, () -> new MatchingService(null, null, 0.5, 0.5));
    }

    @Test void boundsMustBeValidCosines() {
        assertThrows(IllegalStateException.class, () -> new MatchingService(null, null, -2, 0.8));
        assertThrows(IllegalStateException.class, () -> new MatchingService(null, null, 0.2, 1.5));
        assertDoesNotThrow(() -> new MatchingService(null, null, 0.25, 0.80));
    }

    @Test void cacheSizeMustBePositive() {
        assertThrows(IllegalStateException.class, () -> new EmbeddingService(null, 0));
    }

    @Test void geminiSettingsAreRequired() {
        assertThrows(IllegalStateException.class, () -> new GeminiConfig("", "model", 768));
        assertThrows(IllegalStateException.class, () -> new GeminiConfig("key", " ", 768));
        assertThrows(IllegalStateException.class, () -> new GeminiConfig("key", "model", 0));
    }

    @Test void serviceTokenIsRequired() {
        assertThrows(IllegalStateException.class, () -> new InternalTokenFilter(""));
        assertThrows(IllegalStateException.class, () -> new InternalTokenFilter(null));
    }
}
