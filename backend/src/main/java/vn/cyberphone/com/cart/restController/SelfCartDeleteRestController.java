package cyberphone.com.cart.restController;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import cyberphone.com.cart.service.SelfCartDeleteService;
import cyberphone.com.cart.service.CartVariantIdPolicy;
import cyberphone.com.security.integration.AccessRequestGate;

/** RC-10 / S2-FOCUS-CARTDELETE candidate. HTTP route remains denyAll pending G4 and CSRF decision. */
@RestController
public final class SelfCartDeleteRestController {
    private final AccessRequestGate gate;
    private final SelfCartDeleteService service;
    private final Clock clock;
    @Autowired public SelfCartDeleteRestController(AccessRequestGate gate, SelfCartDeleteService service) {
        this(gate,service,Clock.systemUTC());
    }
    public SelfCartDeleteRestController(AccessRequestGate gate, SelfCartDeleteService service, Clock clock) {
        this.gate=Objects.requireNonNull(gate);
        this.service=Objects.requireNonNull(service);
        this.clock=Objects.requireNonNull(clock);
    }
    @DeleteMapping("/api/v1/me/cart/items/{variantId}")
    public ResponseEntity<?> deleteOwnLine(
            @RequestHeader(value="Authorization",required=false) String authorization,
            @PathVariable("variantId") String variantId) {
        // Same bearer-token acceptance checks as GET /me/cart; no client-controlled userId.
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
        // Shared, strict, positive BIGINT path policy (also reusable by future PUT).
        final long parsed;
        try { parsed = CartVariantIdPolicy.requirePositiveBigint(variantId); }
        catch (CartVariantIdPolicy.InvalidVariantId invalid) { return ResponseEntity.status(400).build(); }
        try {
            service.deleteForVerifiedSelf(verified.principal(),parsed);
            return ResponseEntity.status(204).build();
        } catch (SelfCartDeleteService.Forbidden denied) {
            return ResponseEntity.status(403).build();
        } catch (RuntimeException unavailable) {
            // Database errors are masked. No raw SQL, IDs or exception messages in response.
            return ResponseEntity.status(503).build();
        }
    }
}
