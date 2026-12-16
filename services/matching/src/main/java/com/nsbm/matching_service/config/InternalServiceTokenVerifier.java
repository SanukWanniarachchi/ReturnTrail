package com.nsbm.matching_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceTokenVerifier {

    private final String expectedToken;

    public InternalServiceTokenVerifier(
            @Value("${reports.service.token:}") String expectedToken) {
        this.expectedToken = expectedToken;
    }

    public boolean isValid(String providedToken) {

        if (expectedToken == null || expectedToken.isBlank()
                || providedToken == null || providedToken.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                providedToken.getBytes(StandardCharsets.UTF_8)
        );
    }
}