package cyberphone.com.order.service.impl;

import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutFingerprintPolicy;
import cyberphone.com.order.service.CheckoutIdempotencyPolicy;
import cyberphone.com.order.service.CheckoutReplayService;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * Read-only EXISTING order replay. A concurrent writer can commit after NO_EXISTING_ORDER:
 * that result NEVER authorizes a new insert. A future writer must use UNIQUE(request_key),
 * rollback/reload on conflict, RBAC, stock locks and a reviewed transaction protocol.
 */
public class CheckoutReplayServiceImpl implements CheckoutReplayService {
    private final OwnerScopedReader reader;
    public CheckoutReplayServiceImpl(OwnerScopedReader reader) {
        this.reader=Objects.requireNonNull(reader,"owner-scoped reader");
    }
    @Override @Transactional(readOnly=true)
    public Lookup inspect(AccessRequestGate.Principal principal, CheckoutWireRequest request) {
        Objects.requireNonNull(principal,"trusted principal required");
        Objects.requireNonNull(request,"validated request");
        long owner=principal.userId();
        String scoped=CheckoutIdempotencyPolicy.scopedKey(owner,request.idempotencyKey());
        String hash=CheckoutFingerprintPolicy.sha256(request.intent());
        Optional<StoredOrder> existing=Objects.requireNonNull(reader.findByOwnerAndKey(owner,scoped),
                "null replay lookup");
        if (existing.isEmpty()) return new Lookup(Decision.NO_EXISTING_ORDER,null);
        StoredOrder stored=Objects.requireNonNull(existing.get(),"null stored order");
        if (stored.ownerUserId()!=owner || !scoped.equals(stored.scopedKey()))
            throw new IllegalStateException("owner-scoped lookup invariant violated");
        CheckoutIdempotencyPolicy.ReplayDecision verdict=CheckoutIdempotencyPolicy.compareRequestHashes(
                stored.requestHash(),hash);
        return verdict==CheckoutIdempotencyPolicy.ReplayDecision.REPLAY_SAME_REQUEST
                ? new Lookup(Decision.REPLAY_SAME_REQUEST,stored.data())
                : new Lookup(Decision.KEY_REUSE_CONFLICT,null);
    }
}
