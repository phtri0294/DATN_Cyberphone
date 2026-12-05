package cyberphone.com.order.service;

import java.util.Objects;
import cyberphone.com.order.dto.CheckoutWireRequest;

/**
 * CODE0051: pure, internal, FAIL-CLOSED evidence review for an indeterminate
 * Checkout COMMIT. This does not observe a real SQL Server commit or prove the
 * caller's assertions. Only a trusted outer transaction supervisor may supply
 * the facts; do NOT map arbitrary HTTP/client-supplied strings into Evidence.
 * No DB access, no SQL write and no automatic INSERT retry.
 */
public final class CheckoutCommitOutcomeEvidencePolicy {
    public enum Boundary {
        BEFORE_COMMIT, COMMIT_CALL_ENTERED, COMMIT_ACKNOWLEDGED,
        ROLLBACK_CONFIRMED, UNKNOWN
    }
    public enum Signal {
        CONNECTION_LOST_DURING_COMMIT, COMMIT_RESPONSE_TIMEOUT,
        SQL_UNIQUE_VIOLATION, BUSINESS_EXCEPTION, SUCCESS_ACK, OTHER
    }
    public enum Completion {
        TRANSACTION_ENDED, TRANSACTION_ACTIVE, NOT_OBSERVED
    }
    public enum Reporter {
        TRUSTED_OUTER_TRANSACTION_COORDINATOR, UNVERIFIED_OR_EXTERNAL
    }
    public enum Reason {
        READ_ONLY_RECONCILIATION_CANDIDATE,
        REQUEST_KEY_MISMATCH, UNTRUSTED_REPORTER, TRANSACTION_NOT_CONFIRMED_ENDED,
        NOT_AT_COMMIT_BOUNDARY, NOT_INDETERMINATE_COMMIT_SIGNAL
    }
    /**
     * Caller-supplied attestations, NOT proof of commit. Tie to the *original*
     * validated idempotency key, never to a key supplied by another request.
     */
    public record Evidence(String originalIdempotencyKey, Boundary boundary,
                           Signal signal, Completion completion, Reporter reporter) {
        public Evidence {
            Objects.requireNonNull(originalIdempotencyKey, "original idempotency key");
            Objects.requireNonNull(boundary, "observed boundary");
            Objects.requireNonNull(signal, "observed signal");
            Objects.requireNonNull(completion, "transaction closure");
            Objects.requireNonNull(reporter, "trusted reporter");
        }
        // Avoid accidental disclosure of correlation keys in diagnostics/logs.
        @Override public String toString() {
            return "Evidence[originalIdempotencyKey=<redacted>, boundary=" + boundary
                    + ", signal=" + signal + ", completion=" + completion
                    + ", reporter=" + reporter + "]";
        }
    }
    public record Review(Reason reason) {
        public Review { Objects.requireNonNull(reason, "reason"); }
        /** Only a conditional read in a separate transaction; NEVER permission to write. */
        public boolean mayPerformOwnerScopedRead() {
            return reason == Reason.READ_ONLY_RECONCILIATION_CANDIDATE;
        }
        public boolean mayRetryInsertAutomatically() { return false; }
    }

    private CheckoutCommitOutcomeEvidencePolicy() { }

    public static Review review(CheckoutWireRequest original, Evidence evidence) {
        Objects.requireNonNull(original, "original Checkout request");
        Objects.requireNonNull(evidence, "commit-boundary evidence");
        if (!original.idempotencyKey().equals(evidence.originalIdempotencyKey()))
            return new Review(Reason.REQUEST_KEY_MISMATCH);
        if (evidence.reporter() != Reporter.TRUSTED_OUTER_TRANSACTION_COORDINATOR)
            return new Review(Reason.UNTRUSTED_REPORTER);
        if (evidence.completion() != Completion.TRANSACTION_ENDED)
            return new Review(Reason.TRANSACTION_NOT_CONFIRMED_ENDED);
        if (evidence.boundary() != Boundary.COMMIT_CALL_ENTERED)
            return new Review(Reason.NOT_AT_COMMIT_BOUNDARY);
        if (evidence.signal() != Signal.CONNECTION_LOST_DURING_COMMIT
                && evidence.signal() != Signal.COMMIT_RESPONSE_TIMEOUT)
            return new Review(Reason.NOT_INDETERMINATE_COMMIT_SIGNAL);
        return new Review(Reason.READ_ONLY_RECONCILIATION_CANDIDATE);
    }
}
