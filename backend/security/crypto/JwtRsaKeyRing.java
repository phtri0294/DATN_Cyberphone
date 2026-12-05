package cyberphone.com.security.crypto;

import java.security.interfaces.RSAPublicKey;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * CODE0008 -- TRUSTED LOCAL RSA public key selection policy.
 * This only selects a configured verification key; it NEVER validates a JWT.
 * Public keys must be provisioned by a trusted deployment secret/config source,
 * never obtained from an untrusted JWT header, URL, x5u/jku or request parameter.
 * RS256 is an implementation CANDIDATE requiring security review.
 */
public final class JwtRsaKeyRing {
    public enum Purpose { ACCESS, REFRESH }
    private final Map<String, RSAPublicKey> access;
    private final Map<String, RSAPublicKey> refresh;

    public JwtRsaKeyRing(Map<String, RSAPublicKey> accessKeys,
                         Map<String, RSAPublicKey> refreshKeys) {
        this.access = checkedCopy(accessKeys, "access");
        this.refresh = checkedCopy(refreshKeys, "refresh");
        // Distinct key IDs AND distinct physical public keys across token types.
        Set<String> ids = new HashSet<>(access.keySet());
        ids.retainAll(refresh.keySet());
        if (!ids.isEmpty()) throw new IllegalArgumentException("Access and Refresh key IDs must be disjoint");
        for (RSAPublicKey a : access.values()) {
            for (RSAPublicKey r : refresh.values()) {
                if (a.getModulus().equals(r.getModulus()) && a.getPublicExponent().equals(r.getPublicExponent()))
                    throw new IllegalArgumentException("Access/Refresh signing keys must be distinct");
            }
        }
    }
    private static Map<String, RSAPublicKey> checkedCopy(Map<String, RSAPublicKey> source, String label) {
        Objects.requireNonNull(source, label + " trusted key map");
        if (source.isEmpty()) throw new IllegalArgumentException(label + " key map must be nonempty");
        Map<String, RSAPublicKey> checked = new HashMap<>();
        source.forEach((kid, key) -> {
            if (kid == null || !kid.matches("[A-Za-z0-9_-]{1,64}"))
                throw new IllegalArgumentException("invalid configured key ID");
            Objects.requireNonNull(key, "public key");
            if (key.getModulus().bitLength() < 2048)
                throw new IllegalArgumentException("RSA verification key must be at least 2048 bits");
            if (!key.getPublicExponent().testBit(0) || key.getPublicExponent().compareTo(java.math.BigInteger.valueOf(3)) < 0)
                throw new IllegalArgumentException("invalid RSA public exponent");
            checked.put(kid, key);
        });
        return Collections.unmodifiableMap(checked);
    }
    /** Returns null if kid not locally trusted. Never fetch remotely. */
    public RSAPublicKey select(Purpose purpose, String untrustedKid) {
        Objects.requireNonNull(purpose, "purpose");
        if (untrustedKid == null || !untrustedKid.matches("[A-Za-z0-9_-]{1,64}")) return null;
        return (purpose == Purpose.ACCESS ? access : refresh).get(untrustedKid);
    }
    public Set<String> trustedKeyIds(Purpose purpose) {
        Objects.requireNonNull(purpose, "purpose");
        return (purpose == Purpose.ACCESS ? access : refresh).keySet();
    }
}
