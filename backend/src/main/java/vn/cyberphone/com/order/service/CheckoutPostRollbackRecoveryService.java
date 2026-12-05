package cyberphone.com.order.service;

import java.util.Objects;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/** INTERNAL ONLY: no automatic retry, no HTTP route, no database writes. */
public interface CheckoutPostRollbackRecoveryService {
    /** Only RETURN_EXISTING_ORDER may expose a stored order. */
    record Resolution(CheckoutPostRollbackPolicy.Action action, CheckoutReplayData existingOrder) {
        public Resolution {
            Objects.requireNonNull(action, "recovery action");
            if ((action == CheckoutPostRollbackPolicy.Action.RETURN_EXISTING_ORDER)
                    != (existingOrder != null))
                throw new IllegalArgumentException("only successful replay may contain existing order");
        }
    }
    /** The caller must classify a VERIFIED UNIQUE(request_key) failure, not any SQL unique violation.
     * For unknown commit: never replay the write; only perform the owner-scoped read.
     * Caller MUST be outside the failed/ambiguous transaction; this service enforces that gate.
     */
    Resolution resolveAfterCompletedTransaction(
            AccessRequestGate.Principal trustedPrincipal, CheckoutWireRequest originalRequest,
            CheckoutPostRollbackPolicy.Failure verifiedFailure);
}
