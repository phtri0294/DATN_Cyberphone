package cyberphone.com.security.web;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;
import cyberphone.com.security.decision.RefreshCommitCoordinator;

/**
 * CODE0006 candidate: typed cookie ATTRIBUTES only, not a Set-Cookie issuer.
 * Source: approved V3.6 same-site baseline: host-only, HttpOnly, Secure,
 * Path=/api/v1/auth, SameSite=Lax, session absolute expiry 7 days.
 * Cookie name and deployment topology are still OPEN-AUTH-01/02/05.
 * Never call a framework cookie writer before session transaction commit;
 * NEVER put JWT or cookie secrets in logs.
 */
public final class RefreshCookieAttributes {
    private RefreshCookieAttributes() {}
    public static final String APPROVED_SAME_SITE_PATH = "/api/v1/auth";
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,64}");
    private static final long MAX_ABSOLUTE_SECONDS = Duration.ofDays(7).toSeconds();

    public record Settings(String name, String path) {
        public Settings {
            if (name == null || !SAFE_NAME.matcher(name).matches())
                throw new IllegalArgumentException("unapproved/malformed cookie name");
            if (!APPROVED_SAME_SITE_PATH.equals(path))
                throw new IllegalArgumentException("cookie Path outside approved same-site baseline");
            if (name.startsWith("__Host-"))
                throw new IllegalArgumentException("__Host cookie requires Path=/, not approved Path");
        }
    }
    /** No cookie value is held here, eliminating accidental secret serialization. */
    public record Attributes(String name, String path, String sameSite, boolean httpOnly,
                             boolean secure, boolean hostOnly, long maxAgeSeconds) {
        public Attributes {
            new Settings(name, path); // enforce name/path even on direct record construction
            if (!"Lax".equals(sameSite) || !httpOnly || !secure || !hostOnly
                    || maxAgeSeconds < 0 || maxAgeSeconds > MAX_ABSOLUTE_SECONDS)
                throw new IllegalArgumentException("invalid same-site cookie attribute set");
        }
    }
    public enum DecisionCode { READY_FOR_HTTP_LAYER_AFTER_COMMIT, NO_DB_COMMIT,
                               EXPIRED_SESSION, INVALID_ABSOLUTE_EXPIRY }
    public record Plan(DecisionCode status, Attributes attributes) {
        public Plan {
            Objects.requireNonNull(status);
            if ((status == DecisionCode.READY_FOR_HTTP_LAYER_AFTER_COMMIT) != (attributes != null))
                throw new IllegalArgumentException("attribute plan/status mismatch");
        }
    }

    /**
     * Produces a cookie attribute plan ONLY when the prior coordinator reported
     * committed rotation. Caller still MUST verify/mint JWT and bind its value
     * through a framework HTTP cookie builder (this class never serializes JWT).
     */
    public static Plan planRefresh(Settings settings, RefreshCommitCoordinator.Result commit,
                                   Instant trustedNow, Instant sessionAbsoluteExpiresAt) {
        Objects.requireNonNull(settings);
        Objects.requireNonNull(commit, "trusted coordinator result");
        Objects.requireNonNull(trustedNow);
        Objects.requireNonNull(sessionAbsoluteExpiresAt);
        if (!commit.mayIssueAfterCommit()) return new Plan(DecisionCode.NO_DB_COMMIT, null);
        if (!trustedNow.isBefore(sessionAbsoluteExpiresAt))
            return new Plan(DecisionCode.EXPIRED_SESSION, null);
        Duration remaining = Duration.between(trustedNow, sessionAbsoluteExpiresAt);
        if (remaining.compareTo(Duration.ofDays(7)) > 0)
            return new Plan(DecisionCode.INVALID_ABSOLUTE_EXPIRY, null);
        long ttl = remaining.toSeconds();
        if (ttl <= 0) return new Plan(DecisionCode.EXPIRED_SESSION, null);
        return new Plan(DecisionCode.READY_FOR_HTTP_LAYER_AFTER_COMMIT, attributes(settings, ttl));
    }

    /** Clearing matches issue Path/name, host-only, HTTPS and SameSite. */
    public static Attributes planClear(Settings settings) {
        Objects.requireNonNull(settings);
        return attributes(settings, 0);
    }

    private static Attributes attributes(Settings settings, long ttl) {
        return new Attributes(settings.name(), settings.path(), "Lax", true, true, true, ttl);
    }
}
