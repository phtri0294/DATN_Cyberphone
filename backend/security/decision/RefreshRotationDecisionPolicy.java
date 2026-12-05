package cyberphone.com.security.decision;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Task S2-BE-SEC-01-PR-A — LOCAL CANDIDATE.
 * Planned writer: Tri; independent reviewer required: Sang (PENDING).
 * Source: V3.6 approved JWT/refresh + transaction/race policy; AC-A00-04-02.
 *
 * This is a pure *decision* policy, NOT JWT verification, HMAC calculation,
 * persistence, transaction handling, HTTP error mapper or token issuer.
 * The caller MUST verify signature, typ, iss, aud, exp, sub and sid BEFORE
 * constructing VerifiedRefresh, and compute HMAC-SHA256 using a separate key.
 * Calling this with client-supplied/unverified claims is a security defect.
 *
 * The caller MUST serialize row operations by lock/CAS; ROTATE_REQUIRED and
 * REPLAY_REVOKE_REQUIRED are intents, NOT completed changes. After a failed
 * CAS, reload state and re-evaluate within an authorized transaction; never
 * issue the new cookie before successful commit.
 */
public final class RefreshRotationDecisionPolicy {
    private RefreshRotationDecisionPolicy() {}

    private static final Pattern HEX_64 = Pattern.compile("[0-9a-f]{64}");

    public enum Outcome {
        ROTATE_REQUIRED,
        REPLAY_REVOKE_REQUIRED,
        DENY_NO_MUTATION,
        BLOCKED_NEEDS_CONTRACT
    }

    public enum MutationIntent { CAS_ROTATE_ONCE, REVOKE_WITH_AUDIT, NONE }

    /** Only create from a cryptographically VERIFIED token and a computed HMAC digest. */
    public record VerifiedRefresh(UUID sid, Long userId, int generation, String computedHmacHex) {
        public VerifiedRefresh {
            Objects.requireNonNull(sid, "verified sid");
            Objects.requireNonNull(userId, "verified sub");
            if (generation < 0) throw new IllegalArgumentException("generation < 0");
            requireDigest(computedHmacHex, "computedHmacHex");
        }
    }

    /** Immutable snapshot obtained under a DB lock or CAS-compatible query. */
    public record SessionView(UUID sid, Long userId, int rotationCounter, String storedHmacHex,
                              Instant expiresAt, boolean revoked, boolean userActive) {
        public SessionView {
            Objects.requireNonNull(sid, "session sid");
            Objects.requireNonNull(userId, "session userId");
            Objects.requireNonNull(expiresAt, "session absolute expiry");
            if (rotationCounter < 0) throw new IllegalArgumentException("rotationCounter < 0");
            requireDigest(storedHmacHex, "storedHmacHex");
        }
    }

    /** httpStatus = 0 means the service MUST finish transaction / resolve contract. */
    public record Decision(Outcome outcome, MutationIntent mutation, int httpStatus) {
        public Decision {
            Objects.requireNonNull(outcome, "outcome");
            Objects.requireNonNull(mutation, "mutation");
            MutationIntent required = switch (outcome) {
                case ROTATE_REQUIRED -> MutationIntent.CAS_ROTATE_ONCE;
                case REPLAY_REVOKE_REQUIRED -> MutationIntent.REVOKE_WITH_AUDIT;
                default -> MutationIntent.NONE;
            };
            if (mutation != required) throw new IllegalArgumentException("invalid mutation intent");
            int requiredStatus = switch (outcome) {
                case DENY_NO_MUTATION -> 401;
                default -> 0;
            };
            if (httpStatus != requiredStatus) throw new IllegalArgumentException("invalid HTTP status");
        }
        public boolean canIssueNewRefreshBeforeCommit() { return false; }
    }

    private static void requireDigest(String digest, String label) {
        if (digest == null || !HEX_64.matcher(digest).matches()) {
            throw new IllegalArgumentException(label + " must be canonical lowercase hex(64)");
        }
    }

    private static boolean digestEquals(String computed, String stored) {
        // Both canonical fixed-length ASCII hex. Never compare raw tokens with String.equals.
        return MessageDigest.isEqual(computed.getBytes(StandardCharsets.US_ASCII),
                                     stored.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * Decision is side-effect free: session/database unchanged. Token verification
     * and digest calculation MUST have happened outside this method.
     * @param session verified matching DB session, or null when not found
     * @param now authoritative server time (Instant, UTC semantics)
     */
    public static Decision decide(VerifiedRefresh token, SessionView session, Instant now) {
        Objects.requireNonNull(token, "verified token");
        Objects.requireNonNull(now, "now");
        if (session == null) return new Decision(Outcome.DENY_NO_MUTATION, MutationIntent.NONE, 401);
        if (!token.sid().equals(session.sid()) || !token.userId().equals(session.userId())) {
            // Do not mutate any session on a mismatched identity, even if signed.
            return new Decision(Outcome.DENY_NO_MUTATION, MutationIntent.NONE, 401);
        }
        if (session.revoked() || !session.userActive() || !now.isBefore(session.expiresAt())) {
            return new Decision(Outcome.DENY_NO_MUTATION, MutationIntent.NONE, 401);
        }
        // Authenticated stale generation is strict replay: request transactionally
        // REVOKE the matching active session with an audit trail, then return 401.
        // Never revoke based on an invalid signature or untrusted sid.
        if (token.generation() < session.rotationCounter()) {
            return new Decision(Outcome.REPLAY_REVOKE_REQUIRED, MutationIntent.REVOKE_WITH_AUDIT, 0);
        }
        if (token.generation() == session.rotationCounter()
                && digestEquals(token.computedHmacHex(), session.storedHmacHex())) {
            return new Decision(Outcome.ROTATE_REQUIRED, MutationIntent.CAS_ROTATE_ONCE, 0);
        }
        // Signed future-generation or same-generation/different-digest cases
        // have no approved mutation semantics. Never guess and never rotate.
        return new Decision(Outcome.BLOCKED_NEEDS_CONTRACT, MutationIntent.NONE, 0);
    }
}
