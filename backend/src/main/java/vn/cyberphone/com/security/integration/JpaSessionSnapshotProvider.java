package cyberphone.com.security.integration;

import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.AuthSession;
import cyberphone.com.account.repository.AppUserRepository;
import cyberphone.com.account.repository.AuthSessionRepository;
import cyberphone.com.security.decision.AccessSessionGuardPolicy;

/**
 * CODE0010: Spring Data JPA adapter for the verified-token AccessRequestGate.
 * Reads current session and current user (NOT JWT role claims); does not grant RBAC.
 *
 * Contract: userId and sid MUST come from a previously verified Access JWT.
 * NULL means no matching session/user (deny 401); repository/data faults throw,
 * so AccessRequestGate returns BLOCKED_BACKEND_FAILURE rather than granting access.
 * DATETIME2(3) AuthSession.expires_at represents UTC per V3.6 source policy.
 *
 * This is a CANDIDATE; SQL Server transaction and race semantics NOT_RUN.
 * @Transactional(readOnly=true) alone does not prove atomic isolation across
 * concurrent role changes/revocation. Review transaction strategy with SQL Server.
 */
@Service
public class JpaSessionSnapshotProvider implements AccessRequestGate.SessionSnapshotProvider {
    private final AuthSessionRepository sessions;
    private final AppUserRepository users;

    public JpaSessionSnapshotProvider(AuthSessionRepository sessions, AppUserRepository users) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.users = Objects.requireNonNull(users, "users");
    }

    @Override
    @Transactional(readOnly = true)
    public AccessSessionGuardPolicy.GuardSnapshot findCurrent(UUID verifiedSid, long verifiedUserId) {
        Objects.requireNonNull(verifiedSid, "verifiedSid");
        if (verifiedUserId <= 0L) return null;
        Optional<AuthSession> foundSession = sessions.findBySessionPublicId(verifiedSid);
        if (foundSession == null) throw new IllegalStateException("session repository contract violation");
        AuthSession session = foundSession.orElse(null);
        if (session == null) return null;

        // Defense in depth against a faulty repository or accidental cross-user session.
        if (!verifiedSid.equals(session.getSessionPublicId())
                || !Long.valueOf(verifiedUserId).equals(session.getUserId())) return null;

        Optional<AppUser> foundUser = users.findById(verifiedUserId);
        if (foundUser == null) throw new IllegalStateException("user repository contract violation");
        AppUser user = foundUser.orElse(null);
        if (user == null || !Long.valueOf(verifiedUserId).equals(user.getId())) return null;

        if (session.getExpiresAt() == null || user.getStatus() == null
                || user.getRoleVersion() == null || user.getRoleVersion() < 0) {
            throw new IllegalStateException("inconsistent security state in database");
        }

        return new AccessSessionGuardPolicy.GuardSnapshot(
                session.getSessionPublicId(), session.getUserId(),
                session.getExpiresAt().toInstant(ZoneOffset.UTC),
                session.getRevokedAt() != null,
                "ACTIVE".equals(user.getStatus()),
                user.getRoleVersion());
    }
}
