package cyberphone.com.cart.service.impl;

import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.cart.service.SelfCartPutPreflightService;
import cyberphone.com.cart.service.SelfCartPutService;
import cyberphone.com.cart.service.CartUserWriteLock;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0028 candidate: pessimistic lock on the authenticated user's AppUser row
 * serializes all PUTs for that user before reading role/SKU/cart row. A transaction
 * covers lock, current role + SKU check, and write; no native SQL/JPQL is used.
 * Last committed write wins for serial, successfully committed PUTs.
 * DELETE and checkout use the same user-row lock. SQL Server runtime behavior still needs integration testing.
 */
public class SelfCartPutServiceImpl implements SelfCartPutService {
    private final CartUserWriteLock locker;
    private final SelfCartPutPreflightService preflight;
    private final OwnLineUpserter upserter;
    public SelfCartPutServiceImpl(CartUserWriteLock locker, SelfCartPutPreflightService preflight,
                                  OwnLineUpserter upserter) {
        this.locker=Objects.requireNonNull(locker);
        this.preflight=Objects.requireNonNull(preflight);
        this.upserter=Objects.requireNonNull(upserter);
    }
    @Override @Transactional
    public UpdatedLine putForVerifiedSelf(AccessRequestGate.Principal principal, long variantId, int quantity) {
        Objects.requireNonNull(principal,"trusted principal required");
        if (principal.userId()<=0 || variantId<=0 || quantity<1 || quantity>20)
            throw new IllegalArgumentException("invalid cart mutation");
        if (!locker.lockExistingActiveUser(principal.userId())) throw new Forbidden();
        SelfCartPutPreflightService.PreparedPut checked=preflight.prepare(principal,variantId,quantity);
        if (checked.verifiedUserId()!=principal.userId() || checked.variantId()!=variantId || checked.quantity()!=quantity)
            throw new IllegalStateException("preflight changed trusted identifiers");
        upserter.upsert(checked.verifiedUserId(), checked.variantId(), checked.quantity());
        return new UpdatedLine(Long.toString(variantId),quantity);
    }
}
