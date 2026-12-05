package cyberphone.com.security.web;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * CODE0006 local candidate: an HTTP-agnostic, fail-closed request CSRF/Origin decision.
 * Source: approved V3.6 policy section B.4 and /api/v1/auth/refresh (403 CSRF).
 * This class does NOT generate CSRF tokens, issue session-bound tokens, authenticate
 * refresh cookies, validate JWT signatures, implement CORS, or wire Spring Security.
 * expectedServerToken MUST come from trusted server-side session-bound issuance;
 * it MUST NOT simply be copied from an untrusted cookie/header.
 * Same-site HTTPS only by default. Non-HTTPS permitted solely as an explicit local
 * development configuration; production topology remains OPEN-AUTH-01/02.
 */
public final class CsrfOriginPolicy {
    private CsrfOriginPolicy() {}

    public enum Code {
        ELIGIBLE_AFTER_EXTERNAL_AUTH_CHECKS,
        MISSING_ORIGIN_AND_REFERER,
        INVALID_ORIGIN_OR_REFERER,
        CROSS_ORIGIN_DENIED,
        MISSING_TRUSTED_CSRF,
        MISSING_CSRF_HEADER,
        CSRF_MISMATCH
    }

    /** Immutable allowlist. Exact scheme, host and effective port, never suffix match. */
    public static final class Config {
        private final Set<String> allowedOrigins;
        private final boolean requireHttps;

        public Config(Set<String> allowedOrigins, boolean requireHttps) {
            Objects.requireNonNull(allowedOrigins, "allowlist");
            if (allowedOrigins.isEmpty()) throw new IllegalArgumentException("empty origin allowlist");
            Set<String> canonical = new HashSet<>();
            for (String allowed : allowedOrigins) {
                String value = canonicalOrigin(allowed, false, requireHttps);
                if (value == null) throw new IllegalArgumentException("invalid trusted origin configuration");
                canonical.add(value);
            }
            this.allowedOrigins = Set.copyOf(canonical);
            this.requireHttps = requireHttps;
        }
        public Set<String> allowedOrigins() { return allowedOrigins; }
        public boolean requireHttps() { return requireHttps; }
    }

    /**
     * Origin wins if present; invalid Origin MUST NOT fall back to a valid Referer.
     * If Origin is absent, a same-origin Referer may be used per approved policy.
     * A positive result only clears THIS gate; all JWT/session/RBAC checks remain.
     */
    public static Code evaluate(Config config, String origin, String referer,
                                String csrfHeader, String expectedServerToken) {
        Objects.requireNonNull(config, "trusted config");
        // An explicitly present but empty Origin is malformed; never downgrade
        // to Referer fallback when an Origin header was supplied.
        final boolean fromReferer = origin == null;
        final String presented = fromReferer ? referer : origin;
        if (presented == null) return Code.MISSING_ORIGIN_AND_REFERER;
        if (presented.isEmpty()) return Code.INVALID_ORIGIN_OR_REFERER;
        String canonical = canonicalOrigin(presented, fromReferer, config.requireHttps);
        if (canonical == null) return Code.INVALID_ORIGIN_OR_REFERER;
        if (!config.allowedOrigins.contains(canonical)) return Code.CROSS_ORIGIN_DENIED;
        if (!validToken(expectedServerToken)) return Code.MISSING_TRUSTED_CSRF;
        if (!validToken(csrfHeader)) return Code.MISSING_CSRF_HEADER;
        byte[] expected = expectedServerToken.getBytes(StandardCharsets.US_ASCII);
        byte[] actual = csrfHeader.getBytes(StandardCharsets.US_ASCII);
        if (!MessageDigest.isEqual(expected, actual)) return Code.CSRF_MISMATCH;
        return Code.ELIGIBLE_AFTER_EXTERNAL_AUTH_CHECKS;
    }

    /** Syntax limitation here is intentionally conservative for HTTP header values. */
    private static boolean validToken(String token) {
        if (token == null || token.isEmpty() || token.length() > 2048) return false;
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (c < 33 || c > 126) return false;
        }
        return true;
    }

    private static String canonicalOrigin(String raw, boolean referer, boolean requireHttps) {
        if (raw == null || raw.isEmpty() || raw.length() > 2048 || !raw.equals(raw.strip())
                || raw.indexOf('\\') >= 0 || raw.indexOf(',') >= 0) return null;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c < 33 || c == 127) return null;
        }
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null || host.isBlank() || uri.isOpaque()
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                    || uri.getRawAuthority() == null || (!referer && (uri.getRawPath() != null
                    && !uri.getRawPath().isEmpty()))
                    || (!referer && uri.getRawQuery() != null)) return null;
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!scheme.equals("https") && !scheme.equals("http")) return null;
            if (requireHttps && !scheme.equals("https")) return null;
            int port = uri.getPort();
            if (port > 65535 || port < -1 || port == 0) return null;
            if ((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80)) port = -1;
            return scheme + "://" + host.toLowerCase(Locale.ROOT) + (port == -1 ? "" : ":" + port);
        } catch (URISyntaxException | IllegalArgumentException exception) {
            return null;
        }
    }
}
