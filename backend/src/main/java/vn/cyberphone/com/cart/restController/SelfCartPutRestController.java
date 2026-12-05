package cyberphone.com.cart.restController;

import java.time.Clock;
import java.time.Instant;
import java.io.IOException;
import java.util.Enumeration;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import cyberphone.com.cart.service.CartPutWireInputPolicy;
import cyberphone.com.cart.service.CartVariantIdPolicy;
import cyberphone.com.cart.service.SelfCartPutPreflightService;
import cyberphone.com.cart.service.SelfCartPutRequestPolicy;
import cyberphone.com.cart.service.SelfCartPutService;
import cyberphone.com.cart.service.SelfCartPutWireJsonDecoder;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * RC-09 HTTP code candidate, still DENIED by the SecurityFilterChain (including
 * valid Bearer and CSRF). Never relax denyAll without authentication/CSRF review.
 * Returns 200 {data:{variantId,quantity},meta:{requestId}} with no stock reservation.
 * Raw servlet stream is capped BEFORE deserializing; duplicate Content-Type headers are rejected.
 */
@RestController
public final class SelfCartPutRestController {
    public record Meta(String requestId) { }
    public record Success(SelfCartPutService.UpdatedLine data, Meta meta) { }
    private final AccessRequestGate gate;
    private final SelfCartPutService service;
    private final Clock clock;
    @Autowired public SelfCartPutRestController(AccessRequestGate gate, SelfCartPutService service) {
        this(gate,service,Clock.systemUTC());
    }
    public SelfCartPutRestController(AccessRequestGate gate, SelfCartPutService service, Clock clock) {
        this.gate=Objects.requireNonNull(gate);
        this.service=Objects.requireNonNull(service);
        this.clock=Objects.requireNonNull(clock);
    }
    @PutMapping("/api/v1/me/cart/items/{variantId}")
    public ResponseEntity<?> putOwnLine(
            @RequestHeader(value="Authorization",required=false) String authorization,
            @PathVariable("variantId") String variantId,
            HttpServletRequest request) {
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
        final long id;
        final int quantity;
        try {
            id=CartVariantIdPolicy.requirePositiveBigint(variantId);
            // Read no more than 1025 bytes from the servlet stream. @RequestBody byte[]
            // would materialize an unbounded request BEFORE policy validation.
            Enumeration<String> types=request.getHeaders("Content-Type");
            if (types==null || !types.hasMoreElements()) throw new SelfCartPutRequestPolicy.InvalidBody();
            String declared=types.nextElement();
            if (types.hasMoreElements()) throw new SelfCartPutRequestPolicy.InvalidBody();
            CartPutWireInputPolicy.requireJsonContentType(declared);
            byte[] rawBody=request.getInputStream().readNBytes(SelfCartPutWireJsonDecoder.MAX_JSON_BYTES+1);
            quantity=SelfCartPutWireJsonDecoder.decode(rawBody).quantity();
        } catch (IllegalArgumentException | IOException invalid) { return ResponseEntity.status(400).build(); }
        try {
            var updated=service.putForVerifiedSelf(verified.principal(),id,quantity);
            return ResponseEntity.ok(new Success(updated,new Meta(UUID.randomUUID().toString())));
        } catch (SelfCartPutService.Forbidden | SelfCartPutPreflightService.Forbidden denied) {
            return ResponseEntity.status(403).build();
        } catch (SelfCartPutPreflightService.VariantNotFound notFound) {
            return ResponseEntity.status(404).build();
        } catch (SelfCartPutPreflightService.InactiveSkuOrProduct inactive) {
            return ResponseEntity.status(409).build();
        } catch (RuntimeException unavailable) {
            return ResponseEntity.status(503).build();
        }
    }
}
