package cyberphone.com.account.service.impl;

import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.Role;
import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.repository.AppUserRepository;
import cyberphone.com.account.repository.UserRoleRepository;
import cyberphone.com.account.service.MeProfileService;
import cyberphone.com.security.integration.AccessRequestGate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeProfileServiceImpl implements MeProfileService {
    private final AppUserRepository users;
    private final UserRoleRepository userRoles;

    public MeProfileServiceImpl(AppUserRepository users, UserRoleRepository userRoles) {
        this.users = Objects.requireNonNull(users, "users");
        this.userRoles = Objects.requireNonNull(userRoles, "user roles");
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileData getForVerifiedSelf(AccessRequestGate.Principal principal) {
        Objects.requireNonNull(principal, "cryptographically and session-verified principal");
        long trustedUserId = principal.userId();
        if (trustedUserId <= 0) throw new ProfileAccessRevokedException();

        AppUser user = users.findById(trustedUserId)
                .orElseThrow(ProfileAccessRevokedException::new);
        if (!Long.valueOf(trustedUserId).equals(user.getId()) || !"ACTIVE".equals(user.getStatus())) {
            throw new ProfileAccessRevokedException();
        }

        List<UserRole> assignments = Objects.requireNonNull(
                userRoles.findAllByUserId(trustedUserId), "user role list");
        TreeSet<String> codes = new TreeSet<>();
        for (UserRole assignment : assignments) {
            if (assignment == null || !Long.valueOf(trustedUserId).equals(assignment.getUserId())) {
                throw new IllegalStateException("inconsistent role ownership");
            }
            Role role = Objects.requireNonNull(assignment.getRoleIdRef(), "role graph missing Role");
            if (!Objects.equals(role.getId(), assignment.getRoleId())
                    || role.getCode() == null || role.getCode().isBlank()) {
                throw new IllegalStateException("inconsistent role mapping");
            }
            codes.add(role.getCode());
        }
        if (codes.isEmpty()) throw new ProfileAccessRevokedException();

        ProfileData profile = new ProfileData(Long.toString(trustedUserId), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getPhone(), new ArrayList<>(codes));
        if (!profile.id().equals(Long.toString(principal.userId()))) {
            throw new ProfileAccessRevokedException();
        }
        return profile;
    }
}
