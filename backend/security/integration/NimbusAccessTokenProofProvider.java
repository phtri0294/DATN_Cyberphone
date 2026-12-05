package cyberphone.com.security.integration;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import cyberphone.com.security.crypto.JwtRegisteredClaimsPolicy;
import cyberphone.com.security.crypto.NimbusRs256JwtVerifier;

/**
 * CODE0009 source-only production-library bridge to CODE0008 Nimbus verifier.
 * Nimbus real dependency/JUnit NOT_RUN in this offline environment.
 * This component is trusted infrastructure, NEVER supplied by HTTP clients.
 */
public final class NimbusAccessTokenProofProvider implements AccessRequestGate.TokenProofProvider {
    private final NimbusRs256JwtVerifier jwt;
    public NimbusAccessTokenProofProvider(NimbusRs256JwtVerifier jwt) {
        this.jwt = Objects.requireNonNull(jwt, "trusted Nimbus JWT verifier");
    }
    @Override public Optional<JwtRegisteredClaimsPolicy.ParsedClaims> verifyAccess(
            String compactJwt, Instant serverNow) {
        return jwt.verify(JwtRegisteredClaimsPolicy.Kind.ACCESS, compactJwt, serverNow);
    }
}
