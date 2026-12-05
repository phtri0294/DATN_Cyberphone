package cyberphone.com.cart.service.impl;

import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.cart.service.SelfCartDeleteService;
import cyberphone.com.cart.service.CartUserWriteLock;
import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.security.integration.AccessRequestGate;

/** RC-10: AppUser row lock → current role assignment → owner-scoped DELETE.
 * Same lock as PUT, within one Spring service transaction; adapter joins it.
 * Actual AOP, row-lock serialization, revocation and SQL Server behavior require integration tests.
 */
public class SelfCartDeleteServiceImpl implements SelfCartDeleteService {
    private final CartUserWriteLock locker;
    private final SelfCartReadService.CustomerRoleChecker currentCustomer;
    private final OwnLineDeleter deleter;
    public SelfCartDeleteServiceImpl(CartUserWriteLock locker,
                                     SelfCartReadService.CustomerRoleChecker currentCustomer,
                                     OwnLineDeleter deleter) {
        this.locker=Objects.requireNonNull(locker);
        this.currentCustomer=Objects.requireNonNull(currentCustomer);
        this.deleter=Objects.requireNonNull(deleter);
    }
    @Override @Transactional
    public void deleteForVerifiedSelf(AccessRequestGate.Principal principal, long variantId) {
        Objects.requireNonNull(principal, "verified principal required");
        if (variantId <= 0) throw new IllegalArgumentException("invalid variantId");
        long verifiedUserId=principal.userId();
        if (verifiedUserId<=0) throw new IllegalArgumentException("invalid trusted userId");
        // Same AppUser PESSIMISTIC_WRITE lock as PUT, held through this transaction.
        // If the account is missing/inactive, fail before any role lookup or delete.
        if (!locker.lockExistingActiveUser(verifiedUserId)) throw new Forbidden();
        if (!currentCustomer.hasAnyAssignedRole(verifiedUserId)) throw new Forbidden();
        long removed=deleter.deleteOwnLine(verifiedUserId,variantId);
        // UX(user_id,variant_id) guarantees at most one row; if violated, abort transaction.
        if (removed<0 || removed>1) throw new IllegalStateException("inconsistent cart rows");
        // 0 and 1 intentionally both map to HTTP 204. No separate audit event.
    }
}
