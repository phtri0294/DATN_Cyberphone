package cyberphone.com.security.crypto;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * CODE0008 -- PRODUCTION-LIBRARY ADAPTER SOURCE (Nimbus JOSE+JWT 10.10).
 * NOT COMPILED or EXECUTED with REAL Nimbus in this offline environment.
 * Reviewed algorithm decision RS256, key provisioning, critical-header and
 * duplicate-JSON semantics MUST be confirmed with a real Maven/JWT test suite
 * before a HTTP endpoint, database lookup or production trust can use it.
 *
 * Signature is validated BEFORE claims are read. 'kid' is solely a selector
 * for locally configured trusted public keys, never a network key reference.
 */
public final class NimbusRs256JwtVerifier {
    private static final int MAX_COMPACT_LENGTH = 8192;
    private final JwtRsaKeyRing keys;
    private final String issuer;
    private final String audience;

    public NimbusRs256JwtVerifier(JwtRsaKeyRing keys, String issuer, String audience) {
        this.keys = Objects.requireNonNull(keys, "trusted keyring");
        if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank())
            throw new IllegalArgumentException("trusted iss/aud required");
        this.issuer = issuer;
        this.audience = audience;
    }

    /** Empty on any failure. Never treat a decoded-but-unverified claim as trusted. */
    public Optional<JwtRegisteredClaimsPolicy.ParsedClaims> verify(
            JwtRegisteredClaimsPolicy.Kind purpose, String compactJwt, Instant trustedNow) {
        Objects.requireNonNull(purpose, "expected token purpose");
        Objects.requireNonNull(trustedNow, "server clock");
        if (compactJwt == null || compactJwt.length() < 8 || compactJwt.length() > MAX_COMPACT_LENGTH
                || !compactJwt.matches("[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+"))
            return Optional.empty();
        try {
            SignedJWT jwt = SignedJWT.parse(compactJwt);
            JWSHeader header = jwt.getHeader();
            if (!JWSAlgorithm.RS256.equals(header.getAlgorithm())) return Optional.empty();
            if (header.getCriticalParams() != null && !header.getCriticalParams().isEmpty())
                return Optional.empty();
            if (header.getType() != null && !"JWT".equals(header.getType().toString()))
                return Optional.empty();
            if (header.getJWKURL() != null || header.getX509CertURL() != null)
                return Optional.empty();
            JwtRsaKeyRing.Purpose keyPurpose = purpose == JwtRegisteredClaimsPolicy.Kind.ACCESS
                    ? JwtRsaKeyRing.Purpose.ACCESS : JwtRsaKeyRing.Purpose.REFRESH;
            RSAPublicKey key = keys.select(keyPurpose, header.getKeyID());
            if (key == null || !jwt.verify(new RSASSAVerifier(key))) return Optional.empty();

            // DO NOT read the payload until after jwt.verify returns true.
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            List<String> aud = claims.getAudience();
            if (aud == null || aud.size() != 1 || !audience.equals(aud.get(0)))
                return Optional.empty();
            String sub = claims.getSubject();
            if (sub == null || !sub.matches("[1-9][0-9]{0,18}")) return Optional.empty();
            Long numericSub = Long.valueOf(sub);
            String sidText = claims.getStringClaim("sid");
            UUID sid = sidText == null ? null : UUID.fromString(sidText);
            Date iat = claims.getIssueTime(), exp = claims.getExpirationTime();
            JwtRegisteredClaimsPolicy.ParsedClaims candidate =
                new JwtRegisteredClaimsPolicy.ParsedClaims(
                    claims.getStringClaim("typ"), numericSub, sid, claims.getJWTID(),
                    claims.getIssuer(), aud.get(0),
                    iat == null ? null : iat.toInstant(), exp == null ? null : exp.toInstant(),
                    claims.getIntegerClaim("role_version"), claims.getIntegerClaim("generation"));
            if (JwtRegisteredClaimsPolicy.validate(purpose, candidate, issuer, audience, trustedNow)
                    != JwtRegisteredClaimsPolicy.Code.CLAIMS_VALID_NOT_SIGNATURE_PROOF)
                return Optional.empty();
            return Optional.of(candidate);
        } catch (ParseException | JOSEException | IllegalArgumentException ex) {
            // External response is uniform 401; never reveal key, JWT content or parse detail.
            return Optional.empty();
        }
    }
}
