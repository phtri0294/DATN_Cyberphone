package cyberphone.com.order.service;

import java.util.Objects;

/**
 * CODE0053 candidate: fail-closed pre-COMMIT boundary review.
 * An observation from TransactionStatus is NOT a database commit/rollback proof.
 * UNKNOWN preserves legacy fake boundaries; production Spring adapter supplies an
 * explicit status.isRollbackOnly() observation. Caller still needs post-TX gate.
 */
public final class CheckoutTransactionBoundaryStatePolicy {
    private CheckoutTransactionBoundaryStatePolicy() { }

    public enum RollbackOnlyObservation { MARKED, NOT_MARKED, UNKNOWN }
    public enum Decision {
        ABORT_ALREADY_COMPLETED,
        ROLLBACK_ONLY_DO_NOT_COMMIT,
        MAY_ATTEMPT_COMMIT_NOT_PROVEN
    }

    public static Decision beforeCommit(boolean completed,
            RollbackOnlyObservation observation) {
        Objects.requireNonNull(observation, "rollback-only observation");
        if (completed) return Decision.ABORT_ALREADY_COMPLETED;
        if (observation == RollbackOnlyObservation.MARKED)
            return Decision.ROLLBACK_ONLY_DO_NOT_COMMIT;
        return Decision.MAY_ATTEMPT_COMMIT_NOT_PROVEN;
    }
}
