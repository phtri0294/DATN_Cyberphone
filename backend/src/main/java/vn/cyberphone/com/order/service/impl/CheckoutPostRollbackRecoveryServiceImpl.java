package cyberphone.com.order.service.impl;

import java.util.Objects;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutPostRollbackPolicy;
import cyberphone.com.order.service.CheckoutPostRollbackRecoveryService;
import cyberphone.com.order.service.CheckoutRecoveryTransactionGate;
import cyberphone.com.order.service.CheckoutReplayService;
import cyberphone.com.security.integration.AccessRequestGate;

/** CODE0037: read-only post-rollback classification. NOT @Transactional:
 * ReplayService is a separate Spring bean with @Transactional(readOnly=true),
 * invoked only after verifying no outer transaction is active. Never retry INSERT.
 */
public final class CheckoutPostRollbackRecoveryServiceImpl
        implements CheckoutPostRollbackRecoveryService {
    private final CheckoutRecoveryTransactionGate gate;
    private final CheckoutReplayService replay;
    public CheckoutPostRollbackRecoveryServiceImpl(CheckoutRecoveryTransactionGate gate,
            CheckoutReplayService replay) {
        this.gate=Objects.requireNonNull(gate, "transaction completion gate");
        this.replay=Objects.requireNonNull(replay, "owner scoped replay");
    }
    @Override public Resolution resolveAfterCompletedTransaction(
            AccessRequestGate.Principal principal, CheckoutWireRequest request,
            CheckoutPostRollbackPolicy.Failure verifiedFailure) {
        Objects.requireNonNull(principal, "trusted principal");
        Objects.requireNonNull(request, "original strict request");
        Objects.requireNonNull(verifiedFailure, "verified failure classification");
        gate.requireOutsideTransaction(); // before any read (not even a read in a poisoned TX)
        CheckoutReplayService.Lookup observed=Objects.requireNonNull(
                replay.inspect(principal,request), "owner-scoped replay result");
        CheckoutPostRollbackPolicy.Action action=CheckoutPostRollbackPolicy.decide(verifiedFailure,observed);
        return new Resolution(action,
                action==CheckoutPostRollbackPolicy.Action.RETURN_EXISTING_ORDER
                        ? observed.order() : null);
    }
}
