package cyberphone.com.security.decision;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Task S2-BE-SEC-01-PR-A — local code candidate (review PENDING).
 * Approved source: V3.6 JWT policy: verify JWT cryptographically, then
 * check current sid, user ACTIVE, session not revoked/expired and role_version.
 * This class NEVER validates a JWT, authorizes a resource, performs RBAC or
 * reads/writes database. ALLOW_TO_RBAC means continue to backend permission
 * and ownership guards, NOT authorize the HTTP request.
 */
public final class AccessSessionGuardPolicy {
    private AccessSessionGuardPolicy() {}
    public enum Outcome { ALLOW_TO_RBAC, DENY_401 }
    /** JWT claims MUST already be verified with access-specific signing key. */
    public record VerifiedAccess(UUID sid, Long userId, int roleVersion) {
        public VerifiedAccess {
            Objects.requireNonNull(sid,"verified sid");
            Objects.requireNonNull(userId,"verified sub");
            if (roleVersion<0) throw new IllegalArgumentException("negative roleVersion");
        }
    }
    /** Must be loaded from trusted DB for EACH protected request. */
    public record GuardSnapshot(UUID sid, Long userId, Instant sessionExpiresAt,
                                boolean sessionRevoked, boolean userActive,
                                int currentRoleVersion) {
        public GuardSnapshot {
            Objects.requireNonNull(sid,"trusted session sid");
            Objects.requireNonNull(userId,"trusted user id");
            Objects.requireNonNull(sessionExpiresAt,"sessionExpiresAt");
            if (currentRoleVersion<0) throw new IllegalArgumentException("negative currentRoleVersion");
        }
    }
    /** Returns only the session/role-version guard result; never a final resource grant. */
    public static Outcome decide(VerifiedAccess access,GuardSnapshot current,Instant now) {
        Objects.requireNonNull(access,"verified access");
        Objects.requireNonNull(now,"now");
        if (current==null) return Outcome.DENY_401;
        if (!access.sid().equals(current.sid()) || !access.userId().equals(current.userId()))
            return Outcome.DENY_401;
        if (current.sessionRevoked() || !current.userActive() || !now.isBefore(current.sessionExpiresAt()))
            return Outcome.DENY_401;
        if (access.roleVersion()!=current.currentRoleVersion()) return Outcome.DENY_401;
        return Outcome.ALLOW_TO_RBAC;
    }
}
