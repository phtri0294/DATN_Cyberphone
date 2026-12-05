package cyberphone.com.security.integration;

import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.AuthSession;
import cyberphone.com.account.repository.AuthSessionRepository;
import cyberphone.com.security.decision.AccessSessionGuardPolicy;

/**
 * CODE0011 candidate to reduce the inter-query TOCTOU window of CODE0010.
 * Requires an @EntityGraph fetch of userIdRef when loading AuthSession.
 * Only one repository call is used. JPA proxy behavior, actual SQL shape,
 * isolation and concurrency have NOT been tested on real SQL Server.
 *
 * This is deliberately NOT a @Service: CODE0010's existing service remains
 * registered. Wiring this alternative needs a reviewed composition decision;
 * registering both as SessionSnapshotProvider causes ambiguous injection.
 * NEVER claim that a single fetch is an atomic snapshot under SQL Server
 * READ COMMITTED, nor that it prevents a revocation immediately after read.
 */
public class JpaJoinedSessionSnapshotProvider implements AccessRequestGate.SessionSnapshotProvider {
    private final AuthSessionRepository sessions;

    public JpaJoinedSessionSnapshotProvider(AuthSessionRepository sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Override
    @Transactional(readOnly = true)
    public AccessSessionGuardPolicy.GuardSnapshot findCurrent(UUID verifiedSid, long verifiedUserId) {
        Objects.requireNonNull(verifiedSid, "verifiedSid");
        if (verifiedUserId <= 0L) return null;
        Optional<AuthSession> match = sessions.findForGuardBySessionPublicId(verifiedSid);
        if (match == null) throw new IllegalStateException("session repository returned null Optional");
        AuthSession session = match.orElse(null);
        if (session == null) return null;
        if (!verifiedSid.equals(session.getSessionPublicId())
                || !Long.valueOf(verifiedUserId).equals(session.getUserId())) return null;

        AppUser user = session.getUserIdRef();
        if (user == null) throw new IllegalStateException("joined session missing userIdRef");
        if (!Long.valueOf(verifiedUserId).equals(user.getId())) return null;
        if (session.getExpiresAt() == null || user.getStatus() == null
                || user.getRoleVersion() == null || user.getRoleVersion() < 0)
            throw new IllegalStateException("inconsistent security state");

        return new AccessSessionGuardPolicy.GuardSnapshot(
                session.getSessionPublicId(), session.getUserId(),
                session.getExpiresAt().toInstant(ZoneOffset.UTC),
                session.getRevokedAt() != null,
                "ACTIVE".equals(user.getStatus()),
                user.getRoleVersion());
    }
}
