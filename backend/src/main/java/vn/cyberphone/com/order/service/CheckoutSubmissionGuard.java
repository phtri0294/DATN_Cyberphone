package cyberphone.com.order.service;

import java.util.List;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutOwnedCartLine;
import cyberphone.com.order.dto.CheckoutStockSnapshot;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * INTERNAL transactional validation stage: NOT an order writer, permission to commit,
 * HTTP service, reservation or authoritative money/quote calculator.
 * NO_EXISTING_ORDER may race another writer. A future writer MUST check UNIQUE(request_key)
 * and implement rollback + owner-scoped post-rollback reload; this guard is NOT sufficient.
 */
public interface CheckoutSubmissionGuard {
    enum Stage { REPLAY_EXISTING_ORDER, NEEDS_AUTHORITATIVE_PRICE_AND_COMMIT }

    record Observation(Stage stage, long ownerUserId, String scopedKey, String requestHash,
                       CheckoutReplayData replay, List<CheckoutOwnedCartLine> cart,
                       List<CheckoutStockSnapshot> inventory) {
        public Observation {
            Objects.requireNonNull(stage, "stage");
            if (ownerUserId <= 0 || scopedKey == null || scopedKey.isBlank()
                    || requestHash == null || !requestHash.matches("[a-f0-9]{64}"))
                throw new IllegalArgumentException("invalid checkout observation identity");
            cart = List.copyOf(Objects.requireNonNull(cart, "cart"));
            inventory = List.copyOf(Objects.requireNonNull(inventory, "inventory"));
            if ((stage == Stage.REPLAY_EXISTING_ORDER) != (replay != null))
                throw new IllegalArgumentException("only replay may include previous order");
            if (stage == Stage.REPLAY_EXISTING_ORDER && (!cart.isEmpty() || !inventory.isEmpty()))
                throw new IllegalArgumentException("replay must not re-read cart or stock");
            if (stage == Stage.NEEDS_AUTHORITATIVE_PRICE_AND_COMMIT
                    && (cart.isEmpty() || cart.size() != inventory.size()))
                throw new IllegalArgumentException("prepared checkout requires cart + stock");
        }
    }

    @FunctionalInterface interface OwnCartReader {
        List<CheckoutOwnedCartLine> readForVerifiedOwner(long verifiedUserId);
    }

    final class KeyReuseConflict extends IllegalStateException {
        public KeyReuseConflict() { super("idempotency key already used for another request"); }
    }
    final class CheckoutUnavailable extends IllegalStateException {
        public CheckoutUnavailable() { super("cart or stock is no longer eligible for checkout"); }
    }
    final class Forbidden extends SecurityException {
        public Forbidden() { super("active CUSTOMER required"); }
    }

    Observation inspectLocked(AccessRequestGate.Principal principal, CheckoutWireRequest validatedRequest);
}
