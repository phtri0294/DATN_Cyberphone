package cyberphone.com.security.decision;

import java.util.Objects;
import java.util.UUID;

/**
 * Pure decision layer for approved RC-03 branches only.
 * IMPORTANT: a state VERIFIED must be supplied by a real token verifier.
 * This class does NOT verify a JWT, CSRF token, cookie, database status,
 * or perform a transaction/revoke. Unspecified branches remain BLOCKED.
 * Candidate for S2-BE-SEC-01-PR-A, not an approved service/endpoint.
 */
public final class LogoutDecisionPolicy {
    private LogoutDecisionPolicy() {}

    public enum State { VERIFIED, ABSENT, EXPIRED, INVALID }
    public enum Outcome {
        REJECT_CSRF_403, REJECT_SID_MISMATCH_401,
        ACCEPT_REVOKE_204, ACCEPT_IDEMPOTENT_204,
        BLOCKED_NEEDS_CONTRACT
    }

    /**
     * `sid` is required ONLY for a credential previously cryptographically VERIFIED.
     * Disallow accepting an unverified identifier as a verified SID.
     */
    public record Credential(State state, UUID sid) {
        public Credential {
            Objects.requireNonNull(state, "state");
            if ((state == State.VERIFIED) != (sid != null)) {
                throw new IllegalArgumentException("sid must exist iff state VERIFIED");
            }
        }
        public static Credential verified(UUID sid) { return new Credential(State.VERIFIED, Objects.requireNonNull(sid)); }
        public static Credential absent() { return new Credential(State.ABSENT, null); }
        public static Credential expired() { return new Credential(State.EXPIRED, null); }
        public static Credential invalid() { return new Credential(State.INVALID, null); }
    }

    /** Does not contain SID/token in result; chosen session is in independently verified cookie. */
    public record Decision(Outcome outcome, int httpStatus, boolean mayRevokeCookieSession) {
        public Decision {
            Objects.requireNonNull(outcome);
            if (mayRevokeCookieSession != (outcome == Outcome.ACCEPT_REVOKE_204)) {
                throw new IllegalArgumentException("revocation must match decision");
            }
            int expectedStatus = switch (outcome) {
                case REJECT_CSRF_403 -> 403;
                case REJECT_SID_MISMATCH_401 -> 401;
                case ACCEPT_REVOKE_204, ACCEPT_IDEMPOTENT_204 -> 204;
                case BLOCKED_NEEDS_CONTRACT -> 0;
            };
            if (httpStatus != expectedStatus) {
                throw new IllegalArgumentException("HTTP status conflicts with logout outcome");
            }
        }
    }

    public static Decision decide(Credential bearer, Credential refreshCookie,
                                  boolean csrfValid, boolean cookieSessionAlreadyRevoked) {
        Objects.requireNonNull(bearer, "bearer");
        Objects.requireNonNull(refreshCookie, "refreshCookie");
        // CSRF is a mandatory guard on cookie-backed logout. No state changes on failure.
        if (!csrfValid) return new Decision(Outcome.REJECT_CSRF_403, 403, false);
        // Approved RC-03 override: both verified, different SIDs => 401, revoke neither.
        if (bearer.state() == State.VERIFIED && refreshCookie.state() == State.VERIFIED
                && !bearer.sid().equals(refreshCookie.sid())) {
            return new Decision(Outcome.REJECT_SID_MISMATCH_401, 401, false);
        }
        // Approved: verified cookie and matching bearer, or expired/absent bearer.
        boolean bearerAllowed = bearer.state() == State.ABSENT || bearer.state() == State.EXPIRED
                || (bearer.state() == State.VERIFIED && refreshCookie.state() == State.VERIFIED
                    && bearer.sid().equals(refreshCookie.sid()));
        if (refreshCookie.state() == State.VERIFIED && bearerAllowed) {
            if (cookieSessionAlreadyRevoked) {
                return new Decision(Outcome.ACCEPT_IDEMPOTENT_204, 204, false);
            }
            return new Decision(Outcome.ACCEPT_REVOKE_204, 204, true);
        }
        // No guess for invalid/missing refresh cookie, invalid bearer or other corner cases.
        // Controller MUST block/marshal this outcome; 0 is intentionally not an HTTP status.
        return new Decision(Outcome.BLOCKED_NEEDS_CONTRACT, 0, false);
    }
}
