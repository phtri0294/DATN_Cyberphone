package cyberphone.com.security.crypto;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * S2-BE-SEC-01-PR-A — local CODE0005 claims-only security policy.
 * NOT a JWT parser, JWT verifier, crypto proof or authorization decision.
 * A MAINTAINED JOSE library MUST independently validate signature + alg allowlist,
 * `kid`/key selection, duplicate JSON fields, audience representation, and token
 * serialization before a caller may use these results. The caller MUST NOT use
 * CLAIMS_VALID as permission to access a DB row or issue any token by itself.
 * Defaults to zero clock skew: deviations require a reviewed environment decision.
 */
public final class JwtRegisteredClaimsPolicy {
    private JwtRegisteredClaimsPolicy() {}
    public enum Kind { ACCESS, REFRESH }
    public enum Code {
        CLAIMS_VALID_NOT_SIGNATURE_PROOF,
        WRONG_TYPE, WRONG_ISSUER, WRONG_AUDIENCE, MISSING_IDENTIFIER,
        INVALID_TIME, TTL_TOO_LONG, MISSING_ROLE_VERSION, MISSING_GENERATION
    }
    /** Values must originate from a TRUSTED JOSE library after signature verification. */
    public record ParsedClaims(String typ, Long sub, UUID sid, String jti,
                               String issuer, String audience, Instant issuedAt,
                               Instant expiresAt, Integer roleVersion, Integer generation) {}

    /** Strict claims evaluation; no signature/crypto/key checks here. */
    public static Code validate(Kind kind, ParsedClaims claims, String approvedIssuer,
                                String approvedAudience, Instant serverNow) {
        Objects.requireNonNull(kind, "expected token kind");
        Objects.requireNonNull(claims, "claims");
        Objects.requireNonNull(approvedIssuer, "issuer from trusted server config");
        Objects.requireNonNull(approvedAudience, "audience from trusted server config");
        Objects.requireNonNull(serverNow, "trusted server time");
        if (approvedIssuer.isBlank() || approvedAudience.isBlank())
            throw new IllegalArgumentException("trusted issuer/audience configuration missing");
        if (! (kind == Kind.ACCESS ? "access" : "refresh").equals(claims.typ()))
            return Code.WRONG_TYPE;
        if (!approvedIssuer.equals(claims.issuer())) return Code.WRONG_ISSUER;
        if (!approvedAudience.equals(claims.audience())) return Code.WRONG_AUDIENCE;
        if (claims.sub() == null || claims.sub() <= 0 || claims.sid() == null
                || claims.jti() == null || claims.jti().isBlank())
            return Code.MISSING_IDENTIFIER;
        if (claims.issuedAt() == null || claims.expiresAt() == null
                || !claims.issuedAt().isBefore(claims.expiresAt())
                || claims.issuedAt().isAfter(serverNow)
                || !serverNow.isBefore(claims.expiresAt()))
            return Code.INVALID_TIME;
        // Access <=15 minutes; refresh token max <=7 days from issuance as an
        // additional ceiling; DB session absolute 7 days must be separately checked.
        Duration limit = kind == Kind.ACCESS ? Duration.ofMinutes(15) : Duration.ofDays(7);
        if (Duration.between(claims.issuedAt(), claims.expiresAt()).compareTo(limit) > 0)
            return Code.TTL_TOO_LONG;
        if (kind == Kind.ACCESS && (claims.roleVersion() == null || claims.roleVersion() < 0))
            return Code.MISSING_ROLE_VERSION;
        if (kind == Kind.REFRESH && (claims.generation() == null || claims.generation() < 0))
            return Code.MISSING_GENERATION;
        return Code.CLAIMS_VALID_NOT_SIGNATURE_PROOF;
    }
}
