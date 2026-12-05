package cyberphone.com.security.integration;


import cyberphone.com.account.entity.AuthSession;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import cyberphone.com.security.crypto.JwtRegisteredClaimsPolicy;
import cyberphone.com.security.decision.AccessSessionGuardPolicy;

/**
 * CODE0009 -- candidate orchestration of verified Access JWT + current DB snapshot.
 * Design basis: V3.6 approved GET /api/v1/me and signed Access AuthSession guards.
 * This is NOT a Spring Security FilterChain, DB adapter, RBAC authorization or an
 * HTTP response writer. Only a trusted application composition root may inject
 * a TokenProofProvider. In particular never inject a request-controlled provider.
 *
 * Trust sequence: (1) verify cryptographic Access JWT (2) validate typed claims
 * (3) load current session from DB by signed sid/sub (4) compare current role version
 * (5) forward subject/sid to downstream RBAC/ownership checks. Any error fails closed.
 */
public final class AccessRequestGate {
    public enum Outcome { DENY_401, ELIGIBLE_FOR_RBAC, BLOCKED_BACKEND_FAILURE }

    /** NOT a final authorization decision: no permissions/roles are attached. */
    public record Principal(long userId, UUID sid) {
        public Principal {
            if (userId <= 0 || sid == null) throw new IllegalArgumentException("invalid trusted principal");
        }
    }

    /** Principal MUST exist exclusively after all token and session gates pass. */
    public record Result(Outcome outcome, Principal principal) {
        public Result {
            Objects.requireNonNull(outcome, "outcome");
            if ((outcome == Outcome.ELIGIBLE_FOR_RBAC) != (principal != null))
                throw new IllegalArgumentException("principal only for RBAC handoff");
        }
        public boolean canProceedToRbac() { return outcome == Outcome.ELIGIBLE_FOR_RBAC; }
        /** 0 = require a reviewed mapping of backend errors, never treat as HTTP success. */
        public int httpStatusOrZero() { return outcome == Outcome.DENY_401 ? 401 : 0; }
    }

    /** Implemented ONLY by a trusted cryptographic Access JWT verifier, e.g. Nimbus. */
    @FunctionalInterface public interface TokenProofProvider {
        Optional<JwtRegisteredClaimsPolicy.ParsedClaims> verifyAccess(String compactJwt, Instant serverNow);
    }

    /** Must load live current state for EACH request. No cache of role_version. */
    @FunctionalInterface public interface SessionSnapshotProvider {
        AccessSessionGuardPolicy.GuardSnapshot findCurrent(UUID verifiedSid, long verifiedUserId);
    }

    private final TokenProofProvider verifier;
    private final SessionSnapshotProvider snapshots;
    private final String trustedIssuer;
    private final String trustedAudience;

    public AccessRequestGate(TokenProofProvider verifier, SessionSnapshotProvider snapshots,
                             String trustedIssuer, String trustedAudience) {
        this.verifier = Objects.requireNonNull(verifier, "trusted cryptographic verifier");
        this.snapshots = Objects.requireNonNull(snapshots, "trusted database snapshot source");
        if (trustedIssuer == null || trustedIssuer.isBlank()
                || trustedAudience == null || trustedAudience.isBlank())
            throw new IllegalArgumentException("trusted issuer/audience required");
        this.trustedIssuer = trustedIssuer;
        this.trustedAudience = trustedAudience;
    }

    public Result evaluate(String compactAccessJwt, Instant serverNow) {
        Objects.requireNonNull(serverNow, "trusted clock");
        if (compactAccessJwt == null || compactAccessJwt.length() < 8
                || compactAccessJwt.length() > 8192
                || !compactAccessJwt.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"))
            return deny();
        final Optional<JwtRegisteredClaimsPolicy.ParsedClaims> verified;
        try {
            verified = Objects.requireNonNull(verifier.verifyAccess(compactAccessJwt, serverNow),
                    "verifier cannot return null");
        } catch (RuntimeException verifierFailure) {
            // Distinguish unavailable verifier from a tested invalid token.
            // No DB lookup and never propagate raw token/exception to response.
            return blocked();
        }
        if (verified.isEmpty()) return deny();
        var claims = verified.get();
        if (claims == null || JwtRegisteredClaimsPolicy.validate(
                JwtRegisteredClaimsPolicy.Kind.ACCESS, claims,
                trustedIssuer, trustedAudience, serverNow)
                != JwtRegisteredClaimsPolicy.Code.CLAIMS_VALID_NOT_SIGNATURE_PROOF)
            return deny();
        // Claims are cryptographically proven by provider; NEVER use client-provided
        // sid/sub to load a session without first obtaining this proof.
        final AccessSessionGuardPolicy.GuardSnapshot current;
        try {
            current = snapshots.findCurrent(claims.sid(), claims.sub());
        } catch (RuntimeException dbFailure) {
            return blocked();
        }
        var candidate = new AccessSessionGuardPolicy.VerifiedAccess(
                claims.sid(), claims.sub(), claims.roleVersion());
        if (AccessSessionGuardPolicy.decide(candidate, current, serverNow)
                != AccessSessionGuardPolicy.Outcome.ALLOW_TO_RBAC)
            return deny();
        return new Result(Outcome.ELIGIBLE_FOR_RBAC,
                new Principal(claims.sub(), claims.sid()));
    }

    private static Result deny() { return new Result(Outcome.DENY_401, null); }
    private static Result blocked() { return new Result(Outcome.BLOCKED_BACKEND_FAILURE, null); }
}
