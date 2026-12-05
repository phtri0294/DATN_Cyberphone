package cyberphone.com.catalog.service;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * CODE0017 candidate: conservative public-image URL gate while OPS-IMG-01 is OPEN.
 * No configured trusted hosts => publish no image URLs. No server fetch is performed.
 * Host registration is operational approval, not inferred from existing DB image URLs.
 */
public final class TrustedPublicImageUrlPolicy {
    private final Set<String> trustedHosts;
    public TrustedPublicImageUrlPolicy(String commaSeparatedHosts) {
        Objects.requireNonNull(commaSeparatedHosts, "trusted host config");
        Set<String> hosts = new HashSet<>();
        for (String raw : commaSeparatedHosts.split(",", -1)) {
            if (raw.isBlank()) continue;
            String host = raw.trim().toLowerCase(Locale.ROOT);
            if (!validHost(host)) throw new IllegalArgumentException("invalid trusted image host configuration");
            hosts.add(host);
        }
        trustedHosts = Set.copyOf(hosts);
    }
    public boolean isPublic(String rawUrl) {
        if (rawUrl == null || rawUrl.length() > 1000 || rawUrl.isBlank() || trustedHosts.isEmpty()) return false;
        try {
            URI uri = new URI(rawUrl);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null
                    || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)
                    || uri.getRawPath() == null || !uri.getRawPath().startsWith("/")
                    || uri.getRawPath().isBlank() || rawUrl.indexOf('\\') >= 0
                    || !validHost(host.toLowerCase(Locale.ROOT))) return false;
            return trustedHosts.contains(host.toLowerCase(Locale.ROOT));
        } catch (Exception invalid) { return false; }
    }
    private static boolean validHost(String host) {
        if (host.length() > 253 || host.length() < 4 || !host.contains(".")
                || host.equals("localhost") || host.endsWith(".localhost")
                || host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".test")
                || host.matches("[0-9.]+") || host.contains(":") || host.startsWith(".") || host.endsWith(".")) return false;
        for (String part : host.split("\\.", -1)) {
            if (part.isEmpty() || part.length() > 63 || !part.matches("[a-z0-9](?:[a-z0-9-]*[a-z0-9])?")) return false;
        }
        return true;
    }
}
