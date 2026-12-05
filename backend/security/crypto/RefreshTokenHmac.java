package cyberphone.com.security.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * S2-BE-SEC-01-PR-A, CODE0005 LOCAL CANDIDATE (Sang independent review PENDING).
 * Approved V3.6 policy: store only canonical lowercase hex HMAC-SHA256 digest of the
 * current, already-cryptographically-verified Refresh JWT. Use a separate HMAC key,
 * NEVER the JWT signing key. Never log token, key or any intermediate bytes.
 * This component does NOT verify JWT signature, claims, CSRF or database state.
 * Key loading/rotation/custody is environment-specific and remains OPEN.
 */
public final class RefreshTokenHmac {
    private RefreshTokenHmac() {}
    private static final int MIN_KEY_BYTES = 32;  // proposed implementation safety floor
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    /** Caller owns key; the mutable buffer is NOT retained. Does not clear caller's array. */
    public static String computeHex(byte[] separateHmacKey, String rawRefreshJwt) {
        Objects.requireNonNull(rawRefreshJwt, "raw refresh JWT");
        if (rawRefreshJwt.isEmpty()) throw new IllegalArgumentException("empty refresh JWT");
        // Token is the exact compact-JWS ASCII string; no trim/normalization/case folding.
        for (int i = 0; i < rawRefreshJwt.length(); i++) {
            char c = rawRefreshJwt.charAt(i);
            if (c < 0x21 || c > 0x7e)
                throw new IllegalArgumentException("JWT compact serialization must be printable ASCII without spaces");
        }
        return computeHex(separateHmacKey, rawRefreshJwt.getBytes(StandardCharsets.US_ASCII));
    }

    /** Binary form is exposed to permit independently published HMAC test vectors. */
    public static String computeHex(byte[] separateHmacKey, byte[] exactRawTokenBytes) {
        requireKey(separateHmacKey);
        Objects.requireNonNull(exactRawTokenBytes, "token bytes");
        if (exactRawTokenBytes.length == 0) throw new IllegalArgumentException("empty token bytes");
        byte[] keyCopy = separateHmacKey.clone();
        byte[] digest = null;
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(keyCopy, "HmacSHA256"));
            digest = hmac.doFinal(exactRawTokenBytes);
            char[] out = new char[digest.length * 2];
            for (int i = 0; i < digest.length; i++) {
                out[i*2] = HEX[(digest[i] >>> 4) & 0x0f];
                out[i*2+1] = HEX[digest[i] & 0x0f];
            }
            return new String(out);
        } catch (GeneralSecurityException ex) {
            // No secret bytes, raw token or cryptographic exception detail in logs.
            throw new IllegalStateException("HMAC primitive unavailable", ex);
        } finally {
            Arrays.fill(keyCopy, (byte)0);
            if (digest != null) Arrays.fill(digest, (byte)0);
        }
    }

    /** Exact canonical hex(64) only; malformed stored digests fail closed. */
    public static boolean verify(byte[] separateHmacKey, String rawRefreshJwt, String storedHex) {
        // Do not compare raw tokens via String.equals(); compare decoded digest bytes.
        byte[] stored = decodeCanonicalHex(storedHex);
        byte[] actual = null;
        try {
            // Ensure even a calculation exception cannot bypass clearing decoded bytes.
            String calculated = computeHex(separateHmacKey, rawRefreshJwt);
            actual = decodeCanonicalHex(calculated);
            return MessageDigest.isEqual(actual, stored);
        } finally {
            if (actual != null) Arrays.fill(actual, (byte)0);
            Arrays.fill(stored, (byte)0);
        }
    }

    private static void requireKey(byte[] key) {
        Objects.requireNonNull(key, "separate HMAC secret");
        if (key.length < MIN_KEY_BYTES)
            throw new IllegalArgumentException("HMAC key must be at least 32 bytes");
    }

    private static byte[] decodeCanonicalHex(String input) {
        if (input == null || input.length() != 64)
            throw new IllegalArgumentException("stored digest must be lowercase hex(64)");
        byte[] result = new byte[32];
        for (int i = 0; i < result.length; i++) {
            int a = digit(input.charAt(i * 2));
            int b = digit(input.charAt(i * 2 + 1));
            if (a < 0 || b < 0) {
                Arrays.fill(result, (byte)0);
                throw new IllegalArgumentException("stored digest must be lowercase hex(64)");
            }
            result[i] = (byte) ((a << 4) | b);
        }
        return result;
    }
    private static int digit(char c) {
        return c >= '0' && c <= '9' ? c - '0'
            : c >= 'a' && c <= 'f' ? c - 'a' + 10 : -1;
    }
}
