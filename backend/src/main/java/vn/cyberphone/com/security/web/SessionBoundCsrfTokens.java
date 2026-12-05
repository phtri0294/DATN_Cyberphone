package cyberphone.com.security.web;


import cyberphone.com.account.entity.AuthSession;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * CODE0007 LOCAL CANDIDATE — stateless, session/generation-bound CSRF token primitive.
 * Design baseline mandates a CSRF header + strict Origin/Referer allowlist, but DOES NOT
 * approve server-state versus signed-token binding. This is a REVIEWABLE candidate,
 * not an approved production design, an authentication primitive or a complete filter.
 *
 * The caller MUST first authenticate the session, verify refresh JWT signature via a
 * maintained JOSE library, and obtain TrustedSessionScope from trusted server state.
 * Never derive trusted sid/generation or allowed expiry from a request parameter.
 * Tokens are readable bearer secrets: transmit only to authenticated same-origin UI,
 * never log, cache, embed in URL, or place in HttpOnly refresh cookie.
 * Use a dedicated >=32-byte server CSRF signing key independent of JWT/refresh HMAC.
 * Verify CSRF AND trusted Origin/Referer; neither replaces the other. Re-check
 * AuthSession state, revocation and role version after this policy's ACCEPT verdict.
 *
 * Wire: v1.base64url(1 version +16 sid +4 generation +8 expiryEpochSeconds +24 random)
 *       .base64url(32 HMAC-SHA256(domain || payload))
 * Key rotation, issuance endpoint/topology and transport remain explicitly OPEN.
 */
public final class SessionBoundCsrfTokens {
    private SessionBoundCsrfTokens() {}
    private static final byte VERSION=1;
    private static final int NONCE_LEN=24;
    private static final int BODY_LEN=1+16+4+8+NONCE_LEN;
    private static final int TAG_LEN=32;
    private static final int MAX_WIRE_LEN=256;
    private static final byte[] DOMAIN="CyberPhone-V3.6-CSRF-v1\0".getBytes(StandardCharsets.US_ASCII);
    private static final Base64.Encoder ENC=Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DEC=Base64.getUrlDecoder();

    /** Only trusted application code may create this from an authenticated DB session. */
    public record TrustedSessionScope(UUID sid,int generation,Instant absoluteExpiresAt) {
        public TrustedSessionScope {
            Objects.requireNonNull(sid,"trusted session id");
            Objects.requireNonNull(absoluteExpiresAt,"trusted absolute expiry");
            if (generation<0) throw new IllegalArgumentException("negative session generation");
        }
    }
    /** The secret-bearing value is intentionally redacted from toString(). */
    public static final class Issued {
        private final String value;
        private final Instant expiresAt;
        private Issued(String value,Instant expiresAt) { this.value=value;this.expiresAt=expiresAt; }
        public String value() { return value; }
        public Instant expiresAt() { return expiresAt; }
        @Override public String toString() { return "Issued{token=[REDACTED], expiresAt="+expiresAt+"}"; }
    }
    public enum Verification {
        VALID_CSRF_ONLY_CONTINUE_AUTH_ORIGIN_CHECKS,
        MALFORMED, INVALID_MAC, WRONG_SESSION, STALE_GENERATION, EXPIRED_OR_OUT_OF_SESSION
    }
    public static Issued issue(byte[] dedicatedCsrfKey,TrustedSessionScope session,
                               Instant now,Instant desiredExpiry) {
        return issue(dedicatedCsrfKey,session,now,desiredExpiry,new SecureRandom());
    }
    /** Injected random for reproducible tests only. Production calls default SecureRandom. */
    public static Issued issue(byte[] dedicatedCsrfKey,TrustedSessionScope session,
                               Instant now,Instant desiredExpiry,SecureRandom random) {
        requireKey(dedicatedCsrfKey);
        Objects.requireNonNull(session);Objects.requireNonNull(now);
        Objects.requireNonNull(desiredExpiry);Objects.requireNonNull(random);
        if (!now.isBefore(desiredExpiry)
                || desiredExpiry.isAfter(session.absoluteExpiresAt())
                || !now.isBefore(session.absoluteExpiresAt())
                || Duration.between(now,session.absoluteExpiresAt()).compareTo(Duration.ofDays(7))>0)
            throw new IllegalArgumentException("invalid trusted session or requested CSRF expiry");
        long expirySec=desiredExpiry.getEpochSecond();
        if (!Instant.ofEpochSecond(expirySec).isAfter(now))
            throw new IllegalArgumentException("expiry loses validity after seconds normalization");
        byte[] body=new byte[BODY_LEN];
        ByteBuffer b=ByteBuffer.wrap(body);
        b.put(VERSION).putLong(session.sid().getMostSignificantBits())
         .putLong(session.sid().getLeastSignificantBits())
         .putInt(session.generation()).putLong(expirySec);
        byte[] nonce=new byte[NONCE_LEN];
        random.nextBytes(nonce);
        b.put(nonce);
        byte[] signature=null;
        try {
            signature=mac(dedicatedCsrfKey,body);
            return new Issued("v1."+ENC.encodeToString(body)+"."+ENC.encodeToString(signature),
                    Instant.ofEpochSecond(expirySec));
        } finally {
            Arrays.fill(body,(byte)0);Arrays.fill(nonce,(byte)0);
            if (signature!=null) Arrays.fill(signature,(byte)0);
        }
    }
    public static Verification verify(byte[] dedicatedCsrfKey,TrustedSessionScope session,
                                      Instant trustedNow,String presentedToken) {
        requireKey(dedicatedCsrfKey);
        Objects.requireNonNull(session);Objects.requireNonNull(trustedNow);
        if (presentedToken==null || presentedToken.length()>MAX_WIRE_LEN
                || !presentedToken.startsWith("v1.")) return Verification.MALFORMED;
        String[] sections=presentedToken.split("\\.",-1);
        if (sections.length!=3 || !"v1".equals(sections[0])) return Verification.MALFORMED;
        byte[] body=null,tag=null,expected=null;
        try {
            body=canonicalDecode(sections[1]);tag=canonicalDecode(sections[2]);
            if (body==null || tag==null || body.length!=BODY_LEN || tag.length!=TAG_LEN)
                return Verification.MALFORMED;
            expected=mac(dedicatedCsrfKey,body);
            if (!MessageDigest.isEqual(expected,tag)) return Verification.INVALID_MAC;
            ByteBuffer b=ByteBuffer.wrap(body);
            if (b.get()!=VERSION) return Verification.MALFORMED;
            UUID sid=new UUID(b.getLong(),b.getLong());
            int generation=b.getInt();long expirySec=b.getLong();
            if (!session.sid().equals(sid)) return Verification.WRONG_SESSION;
            if (session.generation()!=generation) return Verification.STALE_GENERATION;
            Instant expiry;
            try { expiry=Instant.ofEpochSecond(expirySec); }
            catch (RuntimeException ex) { return Verification.MALFORMED; }
            if (!trustedNow.isBefore(expiry) || expiry.isAfter(session.absoluteExpiresAt())
                    || !trustedNow.isBefore(session.absoluteExpiresAt())
                    || Duration.between(trustedNow,session.absoluteExpiresAt()).compareTo(Duration.ofDays(7))>0)
                return Verification.EXPIRED_OR_OUT_OF_SESSION;
            return Verification.VALID_CSRF_ONLY_CONTINUE_AUTH_ORIGIN_CHECKS;
        } finally {
            if (body!=null) Arrays.fill(body,(byte)0);
            if (tag!=null) Arrays.fill(tag,(byte)0);
            if (expected!=null) Arrays.fill(expected,(byte)0);
        }
    }
    private static byte[] canonicalDecode(String value) {
        if (value.isEmpty() || value.indexOf('=')>=0) return null;
        for (int i=0;i<value.length();i++) {
            char c=value.charAt(i);
            if (!((c>='A' && c<='Z')||(c>='a'&&c<='z')
                    ||(c>='0'&&c<='9')||c=='-'||c=='_')) return null;
        }
        try {
            byte[] decoded=DEC.decode(value);
            if (!ENC.encodeToString(decoded).equals(value)) {
                Arrays.fill(decoded,(byte)0);return null;
            }
            return decoded;
        } catch (IllegalArgumentException e) { return null; }
    }
    private static void requireKey(byte[] key) {
        Objects.requireNonNull(key,"dedicated CSRF key");
        if (key.length<32) throw new IllegalArgumentException("CSRF key must have >=32 bytes");
    }
    private static byte[] mac(byte[] secret,byte[] body) {
        byte[] copy=secret.clone();
        try {
            Mac m=Mac.getInstance("HmacSHA256");
            m.init(new SecretKeySpec(copy,"HmacSHA256"));
            m.update(DOMAIN);
            return m.doFinal(body);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("CSRF MAC unavailable",e);
        } finally { Arrays.fill(copy,(byte)0); }
    }
}
