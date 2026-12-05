package cyberphone.com.order.service;

import java.util.Objects;
import java.util.Optional;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0050 INTERNAL, opt-in Checkout failed-attempt disposition boundary.
 *
 * The enclosing failed / ambiguous transaction MUST already be completed.
 * This class has NO transaction advice, writes, retry callback or HTTP exposure.
 * The recovery bean enforces the outside-transaction gate before performing the
 * independently transactional, verified-owner replay lookup.
 *
 * A duplicate SQL exception is NEVER sufficient to replay unless it has been
 * classified as the SalesOrder.request_key unique-index diagnostic. In contrast,
 * an explicit unknown-commit signal must never authorize an automatic write retry.
 * Callers must not fabricate an unknown-commit signal from an arbitrary failure.
 */
public final class CheckoutPostTransactionDispositionService {
    public enum Status {
        REPLAY_EXISTING_ORDER,
        REJECT_KEY_REUSE,
        VERIFIED_UNIQUE_NO_VISIBLE_ORDER_INVESTIGATE,
        COMMIT_UNKNOWN_DO_NOT_RETRY,
        UNVERIFIED_SQL_FAILURE_NO_REPLAY
    }
    /** Stored order data must ONLY be present after verified same-request replay. */
    public record Disposition(Status status, CheckoutReplayData existingOrder) {
        public Disposition {
            Objects.requireNonNull(status, "status");
            if ((status == Status.REPLAY_EXISTING_ORDER) != (existingOrder != null))
                throw new IllegalArgumentException("only verified replay may expose existing order");
        }
        public boolean mayRetryInsertAutomatically() { return false; }
    }

    private final CheckoutSqlServerUniqueRecoveryDispatcher verifiedUniqueDispatcher;
    private final CheckoutPostRollbackRecoveryService recovery;

    public CheckoutPostTransactionDispositionService(
            CheckoutSqlServerUniqueRecoveryDispatcher verifiedUniqueDispatcher,
            CheckoutPostRollbackRecoveryService recovery) {
        this.verifiedUniqueDispatcher = Objects.requireNonNull(verifiedUniqueDispatcher, "SQL classifier bridge");
        this.recovery = Objects.requireNonNull(recovery, "separate transaction recovery");
    }

    /** Classifies trusted JDBC exception evidence; non-matching diagnostics NEVER read an order. */
    public Disposition afterFailedUniqueInsert(
            AccessRequestGate.Principal principal, CheckoutWireRequest originalRequest,
            Throwable databaseFailure) {
        Objects.requireNonNull(principal, "trusted principal");
        Objects.requireNonNull(originalRequest, "original request");
        Objects.requireNonNull(databaseFailure, "database failure");
        Optional<CheckoutPostRollbackRecoveryService.Resolution> resolution =
                verifiedUniqueDispatcher.resolveIfVerifiedAfterRollback(
                        principal, originalRequest, databaseFailure);
        return resolution.map(value -> translate(value, true))
                .orElseGet(() -> new Disposition(Status.UNVERIFIED_SQL_FAILURE_NO_REPLAY, null));
    }

    /**
     * ONLY for a caller-confirmed ambiguous COMMIT outcome (e.g. lost commit ACK).
     * This is NOT an exception catch-all. No attempted INSERT is ever retried.
     */
    /**
     * LEGACY internal CODE0050 entry point, lacks a typed commit-boundary attestation.
     * Preserve compatibility for preexisting offline probes only; new callers must
     * use afterIndeterminateCommitWithEvidence(). Never expose either over HTTP.
     */
    @Deprecated(since = "CODE0051")
    public Disposition afterIndeterminateCommit(
            AccessRequestGate.Principal principal, CheckoutWireRequest originalRequest) {
        Objects.requireNonNull(principal, "trusted principal");
        Objects.requireNonNull(originalRequest, "original request");
        return translate(recovery.resolveAfterCompletedTransaction(principal, originalRequest,
                CheckoutPostRollbackPolicy.Failure.COMMIT_OUTCOME_UNKNOWN), false);
    }

    /**
     * Preferred CODE0051 opt-in path: fail before any owner-scoped read unless
     * trusted outer transaction evidence supports a possible lost COMMIT ACK.
     * The recovery bean separately checks the ACTUAL Spring transaction state;
     * this method DOES NOT itself prove the reporter's claims or run a write.
     */
    public Disposition afterIndeterminateCommitWithEvidence(
            AccessRequestGate.Principal principal, CheckoutWireRequest originalRequest,
            CheckoutCommitOutcomeEvidencePolicy.Evidence evidence) {
        Objects.requireNonNull(principal, "trusted principal");
        Objects.requireNonNull(originalRequest, "original request");
        CheckoutCommitOutcomeEvidencePolicy.Review review =
                CheckoutCommitOutcomeEvidencePolicy.review(originalRequest, evidence);
        if (!review.mayPerformOwnerScopedRead())
            throw new IllegalStateException("not a verified indeterminate COMMIT boundary");
        return translate(recovery.resolveAfterCompletedTransaction(principal, originalRequest,
                CheckoutPostRollbackPolicy.Failure.COMMIT_OUTCOME_UNKNOWN), false);
    }

    private static Disposition translate(CheckoutPostRollbackRecoveryService.Resolution result,
                                         boolean verifiedUnique) {
        Objects.requireNonNull(result, "owner scoped recovery result");
        return switch (result.action()) {
            case RETURN_EXISTING_ORDER -> new Disposition(Status.REPLAY_EXISTING_ORDER,
                    result.existingOrder());
            case REJECT_KEY_REUSE -> new Disposition(Status.REJECT_KEY_REUSE, null);
            case INVESTIGATE_NO_MATCH_AFTER_UNIQUE_VIOLATION -> {
                if (!verifiedUnique) throw new IllegalStateException("mismatched recovery classification");
                yield new Disposition(Status.VERIFIED_UNIQUE_NO_VISIBLE_ORDER_INVESTIGATE, null);
            }
            case UNKNOWN_COMMIT_DO_NOT_AUTO_RETRY -> {
                if (verifiedUnique) throw new IllegalStateException("mismatched recovery classification");
                yield new Disposition(Status.COMMIT_UNKNOWN_DO_NOT_RETRY, null);
            }
        };
    }
}
