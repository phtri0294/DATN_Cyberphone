package cyberphone.com.order.service;

import java.util.Objects;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutCommitOutcomeEvidencePolicy.*;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0052 INTERNAL CANDIDATE, NOT an HTTP endpoint.
 * Observes the exact BEGIN -> submit(joined) -> commit() invocation boundary;
 * an exception thrown DURING submit is never mislabeled a commit-ACK failure.
 * Only commit-thrown, narrowly classified JDBC transport failures can supply
 * the CODE0051 typed evidence. Even then: READ-ONLY replay, NEVER a second INSERT.
 * Production integration requires Spring transaction + SQL Server tests/G4.
 */
public final class CheckoutProgrammaticTransactionSupervisor {
    /** A boundary must create a REAL transaction; inner @Transactional(REQUIRED) joins it. */
    public interface TransactionBoundary {
        Scope begin();
        interface Scope {
            void commit();
            void rollback();
            boolean isCompleted();
            /** CODE0053: backward-compatible UNKNOWN for offline/legacy boundaries.
             * Production Spring adapter reports the real TransactionStatus flag.
             */
            default CheckoutTransactionBoundaryStatePolicy.RollbackOnlyObservation
            rollbackOnlyObservation() {
                return CheckoutTransactionBoundaryStatePolicy.RollbackOnlyObservation.UNKNOWN;
            }
        }
    }
    public enum Code {
        CREATED, REPLAYED_IN_TRANSACTION, REPLAY_EXISTING_AFTER_FAILURE,
        REJECT_KEY_REUSE, VERIFIED_UNIQUE_NO_VISIBLE_ORDER,
        PRE_COMMIT_FAILURE_NO_RETRY, ROLLBACK_UNCONFIRMED_NO_RETRY,
        COMMIT_UNKNOWN_DO_NOT_RETRY, COMMIT_FAILURE_UNVERIFIED_NO_RETRY,
        COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY
    }
    public record Outcome(Code code, CheckoutReplayData order) {
        public Outcome {
            Objects.requireNonNull(code, "code");
            if ((code == Code.CREATED || code == Code.REPLAYED_IN_TRANSACTION
                    || code == Code.REPLAY_EXISTING_AFTER_FAILURE) != (order != null))
                throw new IllegalArgumentException("order data only after confirmed submit/replay");
        }
        public boolean mayRetryInsertAutomatically() { return false; }
    }

    private final TransactionBoundary boundary;
    private final CheckoutAtomicSubmitService submitter;
    private final CheckoutPostTransactionDispositionService recovery;
    private final CheckoutRecoveryTransactionGate outsideTransaction;

    public CheckoutProgrammaticTransactionSupervisor(TransactionBoundary boundary,
            CheckoutAtomicSubmitService submitter,
            CheckoutPostTransactionDispositionService recovery,
            CheckoutRecoveryTransactionGate outsideTransaction) {
        this.boundary = Objects.requireNonNull(boundary, "trusted transaction boundary");
        this.submitter = Objects.requireNonNull(submitter, "atomic submit bean");
        this.recovery = Objects.requireNonNull(recovery, "owner-scoped recovery bean");
        this.outsideTransaction = Objects.requireNonNull(outsideTransaction, "real TX gate");
    }

    /** Not @Transactional! Spring-managed submit service must JOIN the programmatic TX. */
    public Outcome submitOnce(AccessRequestGate.Principal principal, CheckoutWireRequest original) {
        Objects.requireNonNull(principal, "trusted principal");
        Objects.requireNonNull(original, "strict original Checkout request");
        outsideTransaction.requireOutsideTransaction(); // reject an existing outer transaction
        TransactionBoundary.Scope tx = Objects.requireNonNull(boundary.begin(), "started transaction");
        final CheckoutAtomicSubmitService.Result submitted;
        try {
            submitted = Objects.requireNonNull(submitter.submit(principal, original), "submit result");
        } catch (RuntimeException workFailure) {
            if (!rollbackCompleted(tx)) return new Outcome(Code.ROLLBACK_UNCONFIRMED_NO_RETRY, null);
            try { outsideTransaction.requireOutsideTransaction(); }
            catch (IllegalStateException stillBound) {
                return new Outcome(Code.ROLLBACK_UNCONFIRMED_NO_RETRY, null);
            }
            // Verified UNIQUE collisions can be examined only AFTER rollback.
            return translate(recovery.afterFailedUniqueInsert(principal, original, workFailure),
                    Code.PRE_COMMIT_FAILURE_NO_RETRY);
        } catch (Error fatal) {
            // Do not silently swallow VM/errors. Best-effort rollback and propagate.
            try { if (!tx.isCompleted()) tx.rollback(); }
            catch (RuntimeException cleanupFailure) { fatal.addSuppressed(cleanupFailure); }
            throw fatal;
        }

        // CODE0053: do not attempt COMMIT when Spring has already marked rollback-only.
        // A completed status before COMMIT is anomalous; NEVER return a created order.
        final CheckoutTransactionBoundaryStatePolicy.Decision beforeCommit;
        try {
            beforeCommit = CheckoutTransactionBoundaryStatePolicy.beforeCommit(
                    tx.isCompleted(), tx.rollbackOnlyObservation());
        } catch (RuntimeException observationFailure) {
            // A broken completion/rollback-only status must NOT authorize COMMIT.
            // Attempt cleanup even when isCompleted() itself cannot be queried.
            // Do not trust the cleanup result or perform a recovery database read.
            try { tx.rollback(); }
            catch (RuntimeException cleanupFailure) { observationFailure.addSuppressed(cleanupFailure); }
            return new Outcome(Code.ROLLBACK_UNCONFIRMED_NO_RETRY, null);
        }
        if (beforeCommit == CheckoutTransactionBoundaryStatePolicy.Decision.ABORT_ALREADY_COMPLETED)
            return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
        if (beforeCommit == CheckoutTransactionBoundaryStatePolicy.Decision.ROLLBACK_ONLY_DO_NOT_COMMIT) {
            if (!rollbackCompleted(tx)) return new Outcome(Code.ROLLBACK_UNCONFIRMED_NO_RETRY, null);
            try { outsideTransaction.requireOutsideTransaction(); }
            catch (IllegalStateException unsafeContext) {
                return new Outcome(Code.ROLLBACK_UNCONFIRMED_NO_RETRY, null);
            }
            return new Outcome(Code.PRE_COMMIT_FAILURE_NO_RETRY, null);
        }

        try {
            tx.commit();
        } catch (RuntimeException commitFailure) {
            // The status inspection itself can fail after a lost COMMIT response.
            // Do not let a second exception trigger a caller retry or a recovery read.
            final boolean completed;
            try { completed = tx.isCompleted(); }
            catch (RuntimeException uninspectable) {
                commitFailure.addSuppressed(uninspectable);
                return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
            }
            if (!completed) return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
            // Preserve legacy failure contract: an active Spring TX gate throws,
            // never performs recovery or retry. Do NOT suppress this rejection.
            outsideTransaction.requireOutsideTransaction();
            // CODE0065: even a VERIFIED request_key duplicate thrown by commit() is
            // not evidence that the transaction rolled back. isCompleted() proves
            // closure, NOT rollback vs commit. The duplicate-recovery API requires
            // UNIQUE_REQUEST_KEY_ROLLED_BACK, which cannot be attested here. Do not
            // perform an owner-scoped read, expose order data or retry an INSERT.
            // A caller with independent, trusted COMMIT evidence may reconcile only
            // via the separately gated unknown-commit path, never this branch.
            if (CheckoutSqlServerDuplicateKeyPolicy.classify(commitFailure)
                    == CheckoutSqlServerDuplicateKeyPolicy.Kind.VERIFIED_ORDER_REQUEST_KEY) {
                return new Outcome(Code.COMMIT_FAILURE_UNVERIFIED_NO_RETRY, null);
            }
            CheckoutCommitTransportSignalPolicy.Signal signal =
                    CheckoutCommitTransportSignalPolicy.review(commitFailure);
            if (signal == CheckoutCommitTransportSignalPolicy.Signal.NOT_VERIFIED)
                return new Outcome(Code.COMMIT_FAILURE_UNVERIFIED_NO_RETRY, null);
            Evidence evidence = new Evidence(original.idempotencyKey(),
                    Boundary.COMMIT_CALL_ENTERED,
                    signal == CheckoutCommitTransportSignalPolicy.Signal.CONNECTION_DROPPED
                            ? Signal.CONNECTION_LOST_DURING_COMMIT : Signal.COMMIT_RESPONSE_TIMEOUT,
                    Completion.TRANSACTION_ENDED,
                    Reporter.TRUSTED_OUTER_TRANSACTION_COORDINATOR);
            // The recovery service independently checks the ACTUAL Spring transaction
            // state again and reads in a separate, owner-scoped read-only transaction.
            return translate(recovery.afterIndeterminateCommitWithEvidence(principal, original, evidence),
                    Code.COMMIT_UNKNOWN_DO_NOT_RETRY);
        }
        // commit() returned. A broken status observer cannot justify success or another write.
        try {
            if (!tx.isCompleted()) return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
        } catch (RuntimeException unobservable) {
            return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
        }
        // CODE0053: Spring status.isCompleted() alone does not guarantee its
        // thread-bound TX/synchronization context has been cleaned up. Fail closed.
        try { outsideTransaction.requireOutsideTransaction(); }
        catch (IllegalStateException unsafeContext) {
            return new Outcome(Code.COMMIT_COMPLETION_UNCONFIRMED_NO_RETRY, null);
        }
        return switch (submitted.outcome()) {
            case CREATED -> new Outcome(Code.CREATED, submitted.order());
            case REPLAYED -> new Outcome(Code.REPLAYED_IN_TRANSACTION, submitted.order());
        };
    }

    private static boolean rollbackCompleted(TransactionBoundary.Scope tx) {
        try {
            // CODE0061: a status completed BEFORE our rollback is ambiguous:
            // it could have been committed or closed by another boundary. Never
            // authorize post-failure replay solely from isCompleted() == true.
            if (tx.isCompleted()) return false;
            tx.rollback();
            // Only an observed rollback() return AND completed scope may
            // permit the caller's independent outside-transaction gate/read.
            return tx.isCompleted();
        } catch (RuntimeException failure) {
            return false; // no database reads while rollback may still be pending
        }
    }
    private static Outcome translate(CheckoutPostTransactionDispositionService.Disposition result,
                                     Code defaultFailure) {
        Objects.requireNonNull(result, "recovery result");
        return switch (result.status()) {
            case REPLAY_EXISTING_ORDER -> new Outcome(Code.REPLAY_EXISTING_AFTER_FAILURE,
                    result.existingOrder());
            case REJECT_KEY_REUSE -> new Outcome(Code.REJECT_KEY_REUSE, null);
            case VERIFIED_UNIQUE_NO_VISIBLE_ORDER_INVESTIGATE ->
                    new Outcome(Code.VERIFIED_UNIQUE_NO_VISIBLE_ORDER, null);
            case COMMIT_UNKNOWN_DO_NOT_RETRY -> new Outcome(Code.COMMIT_UNKNOWN_DO_NOT_RETRY, null);
            case UNVERIFIED_SQL_FAILURE_NO_REPLAY -> new Outcome(defaultFailure, null);
        };
    }
}
