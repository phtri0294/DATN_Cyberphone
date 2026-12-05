package cyberphone.com.order.service;

import java.util.Objects;
import java.util.Optional;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/** Candidate read-only idempotency lookup; DOES NOT reserve a key or insert orders. */
public interface CheckoutReplayService {
    enum Decision { NO_EXISTING_ORDER, REPLAY_SAME_REQUEST, KEY_REUSE_CONFLICT }
    record StoredOrder(long id,long ownerUserId,String scopedKey,String requestHash,CheckoutReplayData data) {
        public StoredOrder {
            if (id<=0 || ownerUserId<=0 || scopedKey==null || scopedKey.isBlank()
                    || requestHash==null || data==null || data.orderId()!=id)
                throw new IllegalArgumentException("invalid stored order");
        }
    }
    record Lookup(Decision decision,CheckoutReplayData order) {
        public Lookup {
            Objects.requireNonNull(decision);
            if ((decision==Decision.REPLAY_SAME_REQUEST)!=(order!=null))
                throw new IllegalArgumentException("only same request may expose stored order");
        }
    }
    @FunctionalInterface interface OwnerScopedReader {
        Optional<StoredOrder> findByOwnerAndKey(long verifiedOwnerId,String scopedKey);
    }
    Lookup inspect(AccessRequestGate.Principal trustedPrincipal, CheckoutWireRequest request);
}
