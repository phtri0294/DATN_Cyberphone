package cyberphone.com.account.service;

import java.util.List;
import java.util.Objects;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0012 | Candidate read-only GET /api/v1/me application service.
 * Contract S2 API #23: only the signed-and-session-verified subject is allowed;
 * never read a caller-supplied userId, never expose secrets or other sessions.
 * AccessRequestGate only hands off to RBAC, and this SELF-only operation still
 * requires its explicit verified principal. Real DB consistency NOT_RUN.
 */
public interface MeProfileService {
    /** Deliberately allowlisted public fields. Do not serialize AppUser Entity. */
    public record ProfileData(String id, String username, String email,
                              String fullName, String phone, List<String> roles) {
        public ProfileData {
            if (id == null || !id.matches("[1-9][0-9]*") || username == null || username.isBlank()
                    || email == null || email.isBlank() || fullName == null || fullName.isBlank())
                throw new IllegalArgumentException("invalid public profile");
            Objects.requireNonNull(roles, "current roles");
            roles = List.copyOf(roles);
            if (roles.isEmpty() || roles.stream().anyMatch(r -> r == null || r.isBlank()))
                throw new IllegalArgumentException("missing current roles");
        }
    }

    /** Security state changed after guard snapshot: do not return a profile. */
    final class ProfileAccessRevokedException extends SecurityException {
        public ProfileAccessRevokedException() { super("profile is no longer accessible"); }
    }

    ProfileData getForVerifiedSelf(AccessRequestGate.Principal principal);
}
