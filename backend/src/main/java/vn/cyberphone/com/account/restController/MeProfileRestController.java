package cyberphone.com.account.restController;


import cyberphone.com.account.service.MeProfileService;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0012 source-only Spring MVC endpoint candidate for approved GET /api/v1/me.
 * NEVER trusts any userId from request; only a verified AccessRequestGate principal.
 * NO Spring Boot/Nimbus real/JPA runtime test has been completed.
 * Proposed backend-unavailable 503 mapping REQUIRES HTTP contract review.
 * This controller is NOT a substitute for a reviewed SecurityFilterChain.
 */
@RestController
public final class MeProfileRestController {
    public record Meta(String requestId) {}
    public record Success(MeProfileService.ProfileData data, Meta meta) {}

    private final AccessRequestGate access;
    private final MeProfileService profiles;
    private final Clock clock;

    @Autowired
    public MeProfileRestController(AccessRequestGate access, MeProfileService profiles) {
        this(access, profiles, Clock.systemUTC());
    }

    /** Package-visible clock seam to test boundaries without altering production clock. */
    MeProfileRestController(AccessRequestGate access, MeProfileService profiles, Clock clock) {
        this.access = Objects.requireNonNull(access, "access gate");
        this.profiles = Objects.requireNonNull(profiles, "self profile service");
        this.clock = Objects.requireNonNull(clock, "trusted server clock");
    }

    @GetMapping("/api/v1/me")
    public ResponseEntity<?> getMe(@RequestHeader(value = "Authorization", required = false)
                                    String authorization) {
        // Exact single Bearer token, bounded; do not log or echo the token.
        if (authorization == null || authorization.length() < 15 || authorization.length() > 8200
                || !authorization.regionMatches(true, 0, "Bearer ", 0, 7))
            return ResponseEntity.status(401).build();
        String token = authorization.substring(7);
        if (token.indexOf(' ') >= 0 || token.indexOf('\t') >= 0
                || token.indexOf('\n') >= 0 || token.indexOf('\r') >= 0)
            return ResponseEntity.status(401).build();
        AccessRequestGate.Result verified = access.evaluate(token, Instant.now(clock));
        if (verified.outcome() == AccessRequestGate.Outcome.DENY_401)
            return ResponseEntity.status(401).build();
        if (!verified.canProceedToRbac()) return ResponseEntity.status(503).build();
        try {
            var profile = profiles.getForVerifiedSelf(verified.principal());
            return ResponseEntity.ok(new Success(profile, new Meta(UUID.randomUUID().toString())));
        } catch (MeProfileService.ProfileAccessRevokedException changedState) {
            return ResponseEntity.status(401).build();
        } catch (RuntimeException storageFailure) {
            // No SQL/JPA errors or private profile fields are returned to caller.
            return ResponseEntity.status(503).build();
        }
    }
}
