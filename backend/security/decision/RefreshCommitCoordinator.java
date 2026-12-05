package cyberphone.com.security.decision;


import cyberphone.com.account.entity.AuthSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Task S2-BE-SEC-01-PR-A — local CODE0004 candidate; independent review PENDING (Sang).
 * Source: approved V3.6 AuthSession/JWT policy + STATE_TRANSACTION_RACE_RECOVERY.
 *
 * DO NOT invoke from an HTTP controller with raw/decoded claims: VerifiedRefresh is only a
 * data shape, NOT cryptographic proof. A trusted signature/type/issuer/audience/expiry
 * verifier, key-separated token HMAC, Origin/CSRF checks and DB store adapter remain required.
 *
 * This coordinator cannot validate a SQL transaction: the Store contract REQUIRES a
 * committed atomic CAS or an atomic revoke+audit transaction before returning COMMITTED.
 * The app must not issue JWT, Set-Cookie or HTTP success until ROTATED_COMMITTED.
 * No raw token is accepted or persisted here. No automatic retry with the old token.
 */
public final class RefreshCommitCoordinator {
    private RefreshCommitCoordinator() {}
    private static final Pattern HMAC_HEX = Pattern.compile("[0-9a-f]{64}");

    /** Version must be the actual DB optimistic-lock version, NOT rotation_counter. */
    public record Snapshot(RefreshRotationDecisionPolicy.SessionView row, int version) {
        public Snapshot {
            Objects.requireNonNull(row, "trusted DB row");
            if (version < 0) throw new IllegalArgumentException("negative row version");
        }
    }

    public enum WriteResult { COMMITTED, CONFLICT, UNAVAILABLE }

    /**
     * ALL methods operate against the dedicated V3.6 DB, NEVER the V15 reference DB.
     * rotate: compare sid, sub, rotation_counter, stored digest AND version, update
     * digest+counter+version atomically; preserve absolute expires_at.
     * revokeWithAudit: revoke matching active sid and write REPLAY audit atomically.
     * If transaction fails or rolls back, return UNAVAILABLE, NEVER COMMITTED.
     * This is an interface only, not an implemented SQL/SQL Server adapter.
     */
    public interface Store {
        Snapshot load(UUID sid) throws StoreException;
        WriteResult rotate(Snapshot expected, String nextHmacHex, Instant now) throws StoreException;
        WriteResult revokeWithAudit(Snapshot expected, Instant now) throws StoreException;
    }

    public static final class StoreException extends RuntimeException {
        public StoreException(String message) { super(message); }
        public StoreException(String message, Throwable cause) { super(message, cause); }
    }

    public enum Outcome {
        ROTATED_COMMITTED,
        REPLAY_REVOKED_COMMITTED,
        DENIED_401_NO_MUTATION,
        CONTRACT_BLOCKED_NO_MUTATION,
        PERSISTENCE_FAILED_NO_TOKEN,
        CONFLICT_RETRY_REQUIRED_NO_TOKEN
    }

    /** Result construction is private: callers cannot forge a commit proof object. */
    public static final class Result {
        private final Outcome outcome;
        private final int httpStatus;
        private Result(Outcome outcome) {
            this.outcome = Objects.requireNonNull(outcome, "outcome");
            this.httpStatus = switch (outcome) {
                case DENIED_401_NO_MUTATION, REPLAY_REVOKED_COMMITTED -> 401;
                default -> 0; // mapping of other conditions requires approved HTTP contract
            };
        }
        public Outcome outcome() { return outcome; }
        public int httpStatus() { return httpStatus; }
        /** Caller MAY proceed only after Store reported an actual committed write. */
        public boolean mayIssueAfterCommit() { return outcome == Outcome.ROTATED_COMMITTED; }
    }

    private static Result result(Outcome outcome) { return new Result(outcome); }

    private static boolean equalDigest(String first, String second) {
        return MessageDigest.isEqual(first.getBytes(StandardCharsets.US_ASCII),
                second.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * Evaluate token against a trusted row and attempt its ONE authorized mutation.
     * On CAS collision the row is read once more; a now-stale signed generation
     * triggers strict replay revoke+audit. Never retry the rotation automatically.
     */
    public static Result execute(RefreshRotationDecisionPolicy.VerifiedRefresh verified,
                                 String nextHmacHex, Instant now, Store store) {
        Objects.requireNonNull(verified, "verified refresh token");
        Objects.requireNonNull(now, "trusted UTC time");
        Objects.requireNonNull(store, "session store");
        if (nextHmacHex == null || !HMAC_HEX.matcher(nextHmacHex).matches())
            throw new IllegalArgumentException("next HMAC must be canonical hex(64)");
        try {
            Snapshot before = store.load(verified.sid());
            if (before == null) return result(Outcome.DENIED_401_NO_MUTATION);
            return apply(verified, nextHmacHex, now, store, before, true);
        } catch (StoreException unavailable) {
            // Fail closed. Never expose SQL error/details in public HTTP response.
            return result(Outcome.PERSISTENCE_FAILED_NO_TOKEN);
        }
    }

    private static Result apply(RefreshRotationDecisionPolicy.VerifiedRefresh token,
                                String nextDigest, Instant now, Store store,
                                Snapshot snapshot, boolean allowConflictReload) {
        RefreshRotationDecisionPolicy.Decision decision =
                RefreshRotationDecisionPolicy.decide(token, snapshot.row(), now);
        switch (decision.outcome()) {
            case DENY_NO_MUTATION:
                return result(Outcome.DENIED_401_NO_MUTATION);
            case BLOCKED_NEEDS_CONTRACT:
                return result(Outcome.CONTRACT_BLOCKED_NO_MUTATION);
            case ROTATE_REQUIRED:
                if (snapshot.row().rotationCounter() == Integer.MAX_VALUE
                        || snapshot.version() == Integer.MAX_VALUE
                        || equalDigest(nextDigest, snapshot.row().storedHmacHex())) {
                    // No counter overflow, no no-op rotation, no insecure digest reuse.
                    return result(Outcome.CONTRACT_BLOCKED_NO_MUTATION);
                }
                WriteResult rotate = Objects.requireNonNull(
                        store.rotate(snapshot, nextDigest, now), "store rotation result");
                if (rotate == WriteResult.COMMITTED)
                    return result(Outcome.ROTATED_COMMITTED);
                if (rotate == WriteResult.UNAVAILABLE)
                    return result(Outcome.PERSISTENCE_FAILED_NO_TOKEN);
                break;
            case REPLAY_REVOKE_REQUIRED:
                if (snapshot.version() == Integer.MAX_VALUE)
                    return result(Outcome.CONTRACT_BLOCKED_NO_MUTATION);
                WriteResult revoke = Objects.requireNonNull(
                        store.revokeWithAudit(snapshot, now), "store revoke result");
                if (revoke == WriteResult.COMMITTED)
                    return result(Outcome.REPLAY_REVOKED_COMMITTED);
                if (revoke == WriteResult.UNAVAILABLE)
                    return result(Outcome.PERSISTENCE_FAILED_NO_TOKEN);
                break;
        }
        if (!allowConflictReload) return result(Outcome.CONFLICT_RETRY_REQUIRED_NO_TOKEN);
        // After a conflict, DO NOT replay a rotation write with stale expected state.
        Snapshot refreshed = store.load(token.sid());
        if (refreshed == null) return result(Outcome.DENIED_401_NO_MUTATION);
        // Following a refresh conflict we may only carry out policy's new REPLAY revoke.
        // Other decisions require a new authorized request/contract resolution.
        RefreshRotationDecisionPolicy.Decision afterConflict =
                RefreshRotationDecisionPolicy.decide(token, refreshed.row(), now);
        if (afterConflict.outcome() == RefreshRotationDecisionPolicy.Outcome.REPLAY_REVOKE_REQUIRED)
            return apply(token, nextDigest, now, store, refreshed, false);
        if (afterConflict.outcome() == RefreshRotationDecisionPolicy.Outcome.DENY_NO_MUTATION)
            return result(Outcome.DENIED_401_NO_MUTATION);
        if (afterConflict.outcome() == RefreshRotationDecisionPolicy.Outcome.BLOCKED_NEEDS_CONTRACT)
            return result(Outcome.CONTRACT_BLOCKED_NO_MUTATION);
        return result(Outcome.CONFLICT_RETRY_REQUIRED_NO_TOKEN);
    }
}
