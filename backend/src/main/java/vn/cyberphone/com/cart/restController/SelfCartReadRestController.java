package cyberphone.com.cart.restController;


import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.cart.dto.CartData;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import cyberphone.com.security.integration.AccessRequestGate;

/** CODE0021 GET /api/v1/me/cart; no input userId, no body, no stock writes. */
@RestController
public final class SelfCartReadRestController {
    public record Meta(String requestId) { }
    public record Success(CartData data, Meta meta) { }
    private final AccessRequestGate gate;
    private final SelfCartReadService service;
    private final Clock clock;
    @Autowired
    public SelfCartReadRestController(AccessRequestGate gate, SelfCartReadService service) {
        this(gate,service,Clock.systemUTC());
    }
    public SelfCartReadRestController(AccessRequestGate gate, SelfCartReadService service, Clock clock) {
        this.gate=Objects.requireNonNull(gate);
        this.service=Objects.requireNonNull(service);
        this.clock=Objects.requireNonNull(clock);
    }
    @GetMapping("/api/v1/me/cart")
    public ResponseEntity<?> getOwnCart(@RequestHeader(value="Authorization",required=false) String authorization) {
        if (authorization==null || authorization.length()<15 || authorization.length()>8200
                || !authorization.regionMatches(true,0,"Bearer ",0,7))
            return ResponseEntity.status(401).build();
        String token=authorization.substring(7);
        if (token.indexOf(' ')>=0 || token.indexOf('\t')>=0
                || token.indexOf('\r')>=0 || token.indexOf('\n')>=0)
            return ResponseEntity.status(401).build();
        AccessRequestGate.Result verified=gate.evaluate(token,Instant.now(clock));
        if (verified.outcome()==AccessRequestGate.Outcome.DENY_401)
            return ResponseEntity.status(401).build();
        if (!verified.canProceedToRbac()) return ResponseEntity.status(503).build();
        try {
            CartData data=service.getForVerifiedSelf(verified.principal());
            return ResponseEntity.ok(new Success(data,new Meta(UUID.randomUUID().toString())));
        } catch (SelfCartReadService.Forbidden denied) {
            return ResponseEntity.status(403).build();
        } catch (RuntimeException unavailable) {
            // Never expose SQL/JPA implementation details or inventory identifiers.
            return ResponseEntity.status(503).build();
        }
    }
}
