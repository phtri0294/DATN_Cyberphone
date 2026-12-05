package cyberphone.com.ops;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import cyberphone.com.config.TrustedRsaPemLoader;

/**
 * CODE0014 - offline, JDK-only preflight for the CyberPhone_DATN DEV/TEST backend.
 * No SQL connections, no mutation, no secret echo, no Spring dependency.
 * It does NOT prove DB schema readiness, Spring context startup, or review approval.
 * Run BEFORE the backend when local environment variables and keys are configured.
 */
public final class BackendEnvironmentPreflight {
    private BackendEnvironmentPreflight() {}

    public record Issue(String code, String description) {
        public Issue {
            if (code == null || code.isBlank() || description == null || description.isBlank())
                throw new IllegalArgumentException("issue must contain safe code/description");
        }
    }

    private static final Pattern KID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern DB_NAME = Pattern.compile("(?i)^[A-Za-z0-9_]+$");
    private static final List<String> REQUIRED = List.of(
        "CYBERPHONE_V36_DB_URL", "CYBERPHONE_V36_DB_NAME_EXPECTED",
        "CYBERPHONE_V36_DB_USER", "CYBERPHONE_V36_DB_PASSWORD",
        "CYBERPHONE_V36_JWT_ISSUER", "CYBERPHONE_V36_JWT_AUDIENCE",
        "CYBERPHONE_V36_ACCESS_KID", "CYBERPHONE_V36_REFRESH_KID",
        "CYBERPHONE_V36_ACCESS_PUBKEY_ABSOLUTE_PATH",
        "CYBERPHONE_V36_REFRESH_PUBKEY_ABSOLUTE_PATH");

    /** Error messages deliberately never embed URL, usernames, passwords, key paths or PEM text. */
    public static List<Issue> inspect(Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment");
        List<Issue> issues = new ArrayList<>();
        Map<String, String> vars = new LinkedHashMap<>();
        for (String name : REQUIRED) {
            String value = environment.get(name);
            if (value == null || value.isBlank()) {
                issues.add(new Issue("MISSING_" + name, "Required configuration is missing"));
            } else {
                vars.put(name, value);
            }
        }
        if (vars.containsKey("CYBERPHONE_V36_DB_URL")
                && vars.containsKey("CYBERPHONE_V36_DB_NAME_EXPECTED")) {
            checkSqlServerUrl(vars.get("CYBERPHONE_V36_DB_URL"),
                    vars.get("CYBERPHONE_V36_DB_NAME_EXPECTED"), issues);
        }
        checkKid(vars.get("CYBERPHONE_V36_ACCESS_KID"), "ACCESS", issues);
        checkKid(vars.get("CYBERPHONE_V36_REFRESH_KID"), "REFRESH", issues);
        if (vars.containsKey("CYBERPHONE_V36_ACCESS_KID")
                && vars.get("CYBERPHONE_V36_ACCESS_KID").equals(vars.get("CYBERPHONE_V36_REFRESH_KID"))) {
            issues.add(new Issue("SAME_KID", "Access and Refresh key IDs must be different"));
        }
        RSAPublicKey accessKey = checkPublicKey(
                vars.get("CYBERPHONE_V36_ACCESS_PUBKEY_ABSOLUTE_PATH"), "ACCESS", issues);
        RSAPublicKey refreshKey = checkPublicKey(
                vars.get("CYBERPHONE_V36_REFRESH_PUBKEY_ABSOLUTE_PATH"), "REFRESH", issues);
        if (accessKey != null && refreshKey != null
                && accessKey.getModulus().equals(refreshKey.getModulus())
                && accessKey.getPublicExponent().equals(refreshKey.getPublicExponent())) {
            issues.add(new Issue("SAME_RSA_KEY", "Access and Refresh verification keys must differ"));
        }
        return List.copyOf(issues);
    }

    private static void checkKid(String kid, String label, List<Issue> issues) {
        if (kid != null && !KID.matcher(kid).matches())
            issues.add(new Issue("INVALID_" + label + "_KID", "Key ID syntax is invalid"));
    }

    private static RSAPublicKey checkPublicKey(String path, String label, List<Issue> issues) {
        if (path == null) return null;
        try {
            return TrustedRsaPemLoader.loadPublicKey(Path.of(path));
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            // Do not include OS exceptions: absolute paths can contain personal information.
            issues.add(new Issue("INVALID_" + label + "_PUBLIC_KEY", "Untrusted, weak or invalid RSA public key file"));
            return null;
        }
    }

    private static void checkSqlServerUrl(String url, String expected, List<Issue> issues) {
        if (!DB_NAME.matcher(expected).matches()
                || !(expected.equalsIgnoreCase("Cyberphone_DATN_CODE0083")
                || expected.equalsIgnoreCase("Cyberphone_DATN_CODE0083_TEST"))) {
            issues.add(new Issue("UNSAFE_EXPECTED_DATABASE", "Only isolated Cyberphone_DATN_CODE0083 DEV/TEST databases are allowed"));
        }
        if (url.length() > 4096 || !url.startsWith("jdbc:sqlserver://")) {
            issues.add(new Issue("INVALID_SQLSERVER_URL", "Use jdbc:sqlserver://... URL format"));
            return;
        }
        String[] items = url.substring("jdbc:sqlserver://".length()).split(";", -1);
        if (items[0].isBlank() || items[0].contains("<") || items[0].contains(">")
                || items[0].chars().anyMatch(Character::isWhitespace)) {
            issues.add(new Issue("INVALID_SQLSERVER_HOST", "Server host is missing or unresolved placeholder"));
        }
        Map<String, String> attrs = new LinkedHashMap<>();
        for (int i = 1; i < items.length; i++) {
            String[] kv = items[i].split("=", 2);
            if (kv.length != 2 || kv[0].isBlank() || kv[1].isBlank()) {
                issues.add(new Issue("MALFORMED_SQLSERVER_PROPERTY", "Connection property is malformed"));
                continue;
            }
            String name = kv[0].trim().toLowerCase(Locale.ROOT);
            if (attrs.putIfAbsent(name, kv[1].trim()) != null)
                issues.add(new Issue("DUPLICATE_SQLSERVER_PROPERTY", "Connection URL has duplicate properties"));
            if (name.equals("user") || name.equals("username") || name.equals("password"))
                issues.add(new Issue("CREDENTIAL_IN_DB_URL", "Credentials must be provided through environment only"));
        }
        String selected = attrs.get("databasename");
        if (selected == null || !selected.equalsIgnoreCase(expected))
            issues.add(new Issue("DATABASE_NAME_MISMATCH", "Connection database does not match the approved DATN DEV/TEST name"));
        if (!"true".equalsIgnoreCase(attrs.get("encrypt")))
            issues.add(new Issue("TLS_ENCRYPTION_REQUIRED", "encrypt=true is required"));
        String trust = attrs.get("trustservercertificate");
        if (!"false".equalsIgnoreCase(trust)) {
            // V15-style DEV convenience is permitted only on canonical loopback URLs.
            // Strict TLS certificate validation remains mandatory for all remote SQL servers.
            String server = items[0].toLowerCase(Locale.ROOT);
            boolean isLoopback = server.matches("(?:localhost|127\\.0\\.0\\.1):[0-9]{1,5}");
            boolean noOverrides = attrs.keySet().stream().allMatch(name ->
                    name.equals("databasename") || name.equals("encrypt")
                    || name.equals("trustservercertificate"));
            boolean isDevOrTest = expected.equalsIgnoreCase("Cyberphone_DATN_CODE0083")
                    || expected.equalsIgnoreCase("Cyberphone_DATN_CODE0083_TEST");
            if (!"true".equalsIgnoreCase(trust) || !isLoopback || !noOverrides || !isDevOrTest)
                issues.add(new Issue("TLS_CERT_VALIDATION_REQUIRED",
                        "Certificate bypass is allowed only for local DATN DEV/TEST loopback SQL servers"));
        }
    }

    /** Exit 0 when config passes local inspection; exit 2 otherwise. No network/database activity. */
    public static void main(String[] args) {
        List<Issue> issues = inspect(System.getenv());
        if (issues.isEmpty()) {
            System.out.println("DATN local config preflight PASS (NOT a DB or Spring runtime test)");
            return;
        }
        System.err.println("DATN local config preflight FAILED (" + issues.size() + " findings):");
        for (Issue issue : issues) System.err.println(issue.code() + ": " + issue.description());
        System.exit(2);
    }
}
