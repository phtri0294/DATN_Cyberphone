package cyberphone.com.order.service;

import java.util.Objects;
import java.util.Optional;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/** CODE0038 opt-in bridge: classification -> existing transaction-gated recovery.
 * ONLY call after Spring transaction interceptor has completed rollback. This
 * has no @Transactional wrapper and NEVER retries an INSERT / writes inventory.
 * For non-matching or ambiguous SQL diagnostics it refuses to read/replay.
 * Not called from HTTP; future outer caller must be reviewed for G4.
 */
public final class CheckoutSqlServerUniqueRecoveryDispatcher {
    private final CheckoutPostRollbackRecoveryService recovery;
    public CheckoutSqlServerUniqueRecoveryDispatcher(CheckoutPostRollbackRecoveryService recovery) {
        this.recovery=Objects.requireNonNull(recovery);
    }
    public Optional<CheckoutPostRollbackRecoveryService.Resolution> resolveIfVerifiedAfterRollback(
            AccessRequestGate.Principal principal, CheckoutWireRequest request, Throwable failure) {
        Objects.requireNonNull(principal, "verified user");
        Objects.requireNonNull(request, "original request");
        Objects.requireNonNull(failure, "failed SQL outcome");
        if (CheckoutSqlServerDuplicateKeyPolicy.classify(failure)
                != CheckoutSqlServerDuplicateKeyPolicy.Kind.VERIFIED_ORDER_REQUEST_KEY)
            return Optional.empty();
        return Optional.of(recovery.resolveAfterCompletedTransaction(principal,request,
                CheckoutPostRollbackPolicy.Failure.UNIQUE_REQUEST_KEY_ROLLED_BACK));
    }
}
