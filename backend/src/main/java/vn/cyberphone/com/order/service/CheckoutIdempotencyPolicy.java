package cyberphone.com.order.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * PREPARATORY policy only. SalesOrder.request_key has a GLOBAL UNIQUE INDEX.
 * Prefixing trusted userId avoids one CUSTOMER consuming another user's key.
 * Strict uppercase alphanumeric tokens avoid case-insensitive SQL collations
 * treating visually different keys as different Java strings.
 *
 * CODE0032 CheckoutFingerprintPolicy calculates a versioned candidate V1 normalized intent + requested cart lines hash.
 * The DB read/insert/retry and unique violation translation remain UNIMPLEMENTED.
 */
public final class CheckoutIdempotencyPolicy {
    public enum ReplayDecision { REPLAY_SAME_REQUEST, REJECT_KEY_REUSE }
    private CheckoutIdempotencyPolicy() { }

    public static String scopedKey(long trustedUserId, String clientKey) {
        if (trustedUserId<=0) throw new IllegalArgumentException("invalid trusted user");
        requireClientKey(clientKey);
        String scoped="U"+trustedUserId+"X"+clientKey;
        if (scoped.length()>120) throw new IllegalStateException("SQL Server key length exceeded");
        return scoped;
    }

    public static void requireClientKey(String clientKey) {
        if (clientKey==null || !clientKey.matches("[A-Z0-9]{16,80}"))
            throw new IllegalArgumentException("invalid checkout idempotency token");
    }

    /** Compare a PREVALIDATED 64-hex canonical SHA-256 stored/request hash pair. */
    public static ReplayDecision compareRequestHashes(String storedHash, String requestedHash) {
        requireSha256(storedHash); requireSha256(requestedHash);
        return MessageDigest.isEqual(storedHash.getBytes(StandardCharsets.US_ASCII),
                requestedHash.getBytes(StandardCharsets.US_ASCII))
                ? ReplayDecision.REPLAY_SAME_REQUEST : ReplayDecision.REJECT_KEY_REUSE;
    }
    private static void requireSha256(String hash) {
        if (hash==null || !hash.matches("[a-f0-9]{64}"))
            throw new IllegalArgumentException("untrusted request fingerprint");
    }
}
