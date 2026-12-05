package cyberphone.com.order.service;

import java.util.Objects;

/**
 * Pure decision table for a FUTURE order writer after a failed/ambiguous commit.
 * The actual database transaction MUST be rolled back/closed FIRST. Only THEN
 * call owner-scoped replay in a distinct transaction and pass the LOOKUP here.
 * This class never catches SQL exceptions, does not run a retry or access a DB.
 */
public final class CheckoutPostRollbackPolicy {
    public enum Failure {
        /** Unique request_key constraint violation after the attempted insert was rolled back. */
        UNIQUE_REQUEST_KEY_ROLLED_BACK,
        /** Client/server cannot tell whether the DB commit completed (timeout, lost ACK). */
        COMMIT_OUTCOME_UNKNOWN
    }
    public enum Action {
        RETURN_EXISTING_ORDER,
        REJECT_KEY_REUSE,
        INVESTIGATE_NO_MATCH_AFTER_UNIQUE_VIOLATION,
        UNKNOWN_COMMIT_DO_NOT_AUTO_RETRY
    }
    private CheckoutPostRollbackPolicy() { }

    public static Action decide(Failure failure, CheckoutReplayService.Lookup observedAfterRollback) {
        Objects.requireNonNull(failure, "classify only a proven DB failure condition");
        Objects.requireNonNull(observedAfterRollback, "new owner-scoped lookup required");
        return switch (observedAfterRollback.decision()) {
            case REPLAY_SAME_REQUEST -> Action.RETURN_EXISTING_ORDER;
            case KEY_REUSE_CONFLICT -> Action.REJECT_KEY_REUSE;
            case NO_EXISTING_ORDER -> failure == Failure.UNIQUE_REQUEST_KEY_ROLLED_BACK
                    ? Action.INVESTIGATE_NO_MATCH_AFTER_UNIQUE_VIOLATION
                    : Action.UNKNOWN_COMMIT_DO_NOT_AUTO_RETRY;
        };
    }
}
