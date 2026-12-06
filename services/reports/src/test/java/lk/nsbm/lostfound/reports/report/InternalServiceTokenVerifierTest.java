package lk.nsbm.lostfound.reports.report;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InternalServiceTokenVerifierTest {

    @Test
    void acceptsOnlyConfiguredToken() {
        InternalServiceTokenVerifier verifier = new InternalServiceTokenVerifier("fictional-secret");

        assertTrue(verifier.isValid("fictional-secret"));
        assertFalse(verifier.isValid("incorrect-secret"));
        assertFalse(verifier.isValid(null));
        assertFalse(verifier.isValid(""));
    }

    @Test
    void failsClosedWhenNoTokenIsConfigured() {
        InternalServiceTokenVerifier verifier = new InternalServiceTokenVerifier("");

        assertFalse(verifier.isValid("fictional-secret"));
    }
}
