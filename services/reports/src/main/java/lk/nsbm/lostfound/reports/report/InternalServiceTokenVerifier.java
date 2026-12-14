package lk.nsbm.lostfound.reports.report;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceTokenVerifier {

    public static final String HEADER_NAME = "X-Internal-Service-Token";
    public static final String TOKEN_PROPERTY = "INTERNAL_SERVICE_TOKEN";

    private final byte[] expectedToken;

    public InternalServiceTokenVerifier(
            @Value("${INTERNAL_SERVICE_TOKEN:}") String configuredToken) {
        this.expectedToken = configuredToken == null
                ? new byte[0] : configuredToken.getBytes(StandardCharsets.UTF_8);
    }

    public boolean isValid(String suppliedToken) {
        if (expectedToken.length == 0 || suppliedToken == null || suppliedToken.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(expectedToken, suppliedToken.getBytes(StandardCharsets.UTF_8));
    }
}
