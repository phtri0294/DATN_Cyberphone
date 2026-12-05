package cyberphone.com.order.service;

import java.util.Objects;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.security.integration.AccessRequestGate;

/** INTERNAL ONLY. No public HTTP route or automatic retry after ambiguous commit. */
public interface CheckoutAtomicSubmitService {
    enum Outcome { CREATED, REPLAYED }
    record Result(Outcome outcome, CheckoutReplayData order) {
        public Result { Objects.requireNonNull(outcome); Objects.requireNonNull(order); }
    }
    Result submit(AccessRequestGate.Principal trustedPrincipal, CheckoutWireRequest strictRequest);
}
