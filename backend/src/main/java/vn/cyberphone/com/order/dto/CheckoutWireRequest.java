package cyberphone.com.order.dto;

import java.util.Objects;
import cyberphone.com.order.service.CheckoutIdempotencyPolicy;

/** Strictly parsed untrusted wire values, never an authenticated or payable order. */
public record CheckoutWireRequest(String idempotencyKey, CheckoutIntent intent) {
    public CheckoutWireRequest {
        CheckoutIdempotencyPolicy.requireClientKey(idempotencyKey);
        Objects.requireNonNull(intent, "validated checkout intent");
    }
}
