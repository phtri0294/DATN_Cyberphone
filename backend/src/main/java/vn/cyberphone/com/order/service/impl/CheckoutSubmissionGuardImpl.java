package cyberphone.com.order.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.cart.service.CartUserWriteLock;
import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.order.dto.CheckoutIntentLine;
import cyberphone.com.order.dto.CheckoutOwnedCartLine;
import cyberphone.com.order.dto.CheckoutStockSnapshot;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutFingerprintPolicy;
import cyberphone.com.order.service.CheckoutIdempotencyPolicy;
import cyberphone.com.order.service.CheckoutReplayService;
import cyberphone.com.order.service.CheckoutStockLock;
import cyberphone.com.order.service.CheckoutSubmissionGuard;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0034 candidate: AppUser PESSIMISTIC_WRITE lock → any current role → owner-scoped
 * idempotency replay → exact owner cart snapshot → sorted inventory row locks.
 * Spring @Transactional must cover EVERY step; real AOP / SQL Server still NOT_RUN.
 * This is READ / LOCK only; there is NO order insert, stock reservation, payment,
 * coupon application, shipping price, cart clear, or HTTP mapping here.
 * May NOT be used as a shortcut to commit after NO_EXISTING_ORDER.
 */
public class CheckoutSubmissionGuardImpl implements CheckoutSubmissionGuard {
    private final CartUserWriteLock userLocker;
    private final SelfCartReadService.CustomerRoleChecker customer;
    private final CheckoutReplayService replay;
    private final OwnCartReader ownedCart;
    private final CheckoutStockLock inventory;

    public CheckoutSubmissionGuardImpl(CartUserWriteLock userLocker,
            SelfCartReadService.CustomerRoleChecker customer, CheckoutReplayService replay,
            OwnCartReader ownedCart, CheckoutStockLock inventory) {
        this.userLocker = Objects.requireNonNull(userLocker, "same lock as Cart PUT/DELETE");
        this.customer = Objects.requireNonNull(customer, "current role-assignment checker");
        this.replay = Objects.requireNonNull(replay, "owner-scoped replay");
        this.ownedCart = Objects.requireNonNull(ownedCart, "authoritative owner cart reader");
        this.inventory = Objects.requireNonNull(inventory, "sorted stock row locker");
    }

    @Override @Transactional
    public Observation inspectLocked(AccessRequestGate.Principal principal, CheckoutWireRequest request) {
        Objects.requireNonNull(principal, "trusted principal required");
        Objects.requireNonNull(request, "validated strict JSON Checkout request required");
        long owner = principal.userId();
        if (owner <= 0) throw new Forbidden();
        if (!userLocker.lockExistingActiveUser(owner)) throw new Forbidden();
        if (!customer.isEligibleForCheckout(owner)) throw new Forbidden();

        String scoped = CheckoutIdempotencyPolicy.scopedKey(owner, request.idempotencyKey());
        String hash = CheckoutFingerprintPolicy.sha256(request.intent());
        CheckoutReplayService.Lookup match = Objects.requireNonNull(replay.inspect(principal, request),
                "owner-scoped idempotency decision");
        if (match.decision() == CheckoutReplayService.Decision.KEY_REUSE_CONFLICT)
            throw new KeyReuseConflict();
        if (match.decision() == CheckoutReplayService.Decision.REPLAY_SAME_REQUEST)
            return new Observation(Stage.REPLAY_EXISTING_ORDER, owner, scoped, hash,
                    Objects.requireNonNull(match.order()), List.of(), List.of());
        if (match.decision() != CheckoutReplayService.Decision.NO_EXISTING_ORDER)
            throw new IllegalStateException("unknown idempotency decision");

        List<CheckoutOwnedCartLine> actual = new ArrayList<>(Objects.requireNonNull(
                ownedCart.readForVerifiedOwner(owner), "owner cart lookup"));
        List<CheckoutIntentLine> requested = request.intent().cartLines(); // sorted and unique by DTO
        if (actual.size() != requested.size() || actual.isEmpty() || actual.size() > 200)
            throw new CheckoutUnavailable();
        if (actual.contains(null)) throw new CheckoutUnavailable();
        actual.sort(Comparator.comparingLong(CheckoutOwnedCartLine::variantId));
        long previous = 0;
        List<Long> variantIds = new ArrayList<>(requested.size());
        for (int i = 0; i < requested.size(); i++) {
            CheckoutOwnedCartLine db = actual.get(i);
            CheckoutIntentLine input = requested.get(i);
            if (db.ownerUserId() != owner || db.variantId() <= previous ||
                    db.variantId() != input.variantId() || db.quantity() != input.quantity())
                throw new CheckoutUnavailable();
            previous = db.variantId();
            variantIds.add(db.variantId());
        }

        // Stock locks are acquired only after full cart/snapshot verification.
        // Sorted unique IDs match the JPA stock lock contract to reduce deadlock risk.
        List<CheckoutStockSnapshot> lockedStock = Objects.requireNonNull(
                inventory.lockSortedUniqueVariants(List.copyOf(variantIds)), "locked stock rows");
        if (lockedStock.size() != actual.size()) throw new CheckoutUnavailable();
        for (int i = 0; i < actual.size(); i++) {
            CheckoutStockSnapshot stock = lockedStock.get(i);
            if (stock == null || stock.variantId() != actual.get(i).variantId()
                    || stock.available() < actual.get(i).quantity())
                throw new CheckoutUnavailable();
        }
        // Validation is only a snapshot for FUTURE server quote + commit INSIDE this TX;
        // currently returning releases all locks. It NEVER authorizes a later insert.
        return new Observation(Stage.NEEDS_AUTHORITATIVE_PRICE_AND_COMMIT,
                owner, scoped, hash, null, actual, lockedStock);
    }
}
