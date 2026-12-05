package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor;
import cyberphone.com.order.service.CheckoutWireJsonDecoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

/** CODE0075 #36: opt-in checkout boundary; no implicit retry on ambiguous COMMIT. */
@RestController
public class CheckoutSubmitRestController {
    private final RequestAccess access;
    private final CheckoutProgrammaticTransactionSupervisor checkout;
    private final boolean enabled;
    public CheckoutSubmitRestController(RequestAccess access,
            CheckoutProgrammaticTransactionSupervisor checkout,
            @Value("${cyberphone.sprint3.checkout-writes-enabled:false}") boolean enabled) {
        this.access=access;this.checkout=checkout;this.enabled=enabled;
    }
    @PostMapping("/api/v1/orders")
    public ResponseEntity<?> submit(@RequestHeader(value="Authorization",required=false)String token,
            @RequestHeader(value="Content-Type",required=false)String contentType,@RequestBody byte[] raw) {
        var principal=access.requirePermissionPrincipal(token,"ORDER_CREATE");
        if(!enabled)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Checkout write is disabled pending SQL transaction and G4 review");
        final CheckoutWireRequest request;
        try {request=CheckoutWireJsonDecoder.decode(contentType,raw);}
        catch(IllegalArgumentException bad) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid checkout request");
        }
        var result=checkout.submitOnce(principal,request);
        return switch (result.code()) {
            case CREATED -> ResponseEntity.status(201).body(new Envelope<>(result.order()));
            case REPLAYED_IN_TRANSACTION, REPLAY_EXISTING_AFTER_FAILURE ->
                ResponseEntity.ok(new Envelope<>(result.order()));
            case REJECT_KEY_REUSE -> ResponseEntity.status(409).body(new Envelope<>(Map.of("code","IDEMPOTENCY_KEY_CONFLICT")));
            // No automatic retry of INSERT; clients must look up reconciliation state externally.
            default -> ResponseEntity.status(503).body(new Envelope<>(Map.of(
                    "code",result.code().name(),"retryAllowed",false)));
        };
    }
}
