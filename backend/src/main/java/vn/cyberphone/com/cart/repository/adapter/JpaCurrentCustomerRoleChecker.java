package cyberphone.com.cart.repository.adapter;


import cyberphone.com.cart.service.SelfCartReadService;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.account.entity.Role;
import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.repository.UserRoleRepository;

/** Reads current role assignments; customer-only actions remain distinct from all-role cart/checkout access. */
public class JpaCurrentCustomerRoleChecker implements SelfCartReadService.CustomerRoleChecker {
    private final UserRoleRepository userRoles;
    public JpaCurrentCustomerRoleChecker(UserRoleRepository userRoles) {
        this.userRoles=Objects.requireNonNull(userRoles);
    }
    @Override @Transactional(readOnly=true)
    public boolean isCurrentCustomer(long verifiedUserId) {
        return hasAnyRole(verifiedUserId, "CUSTOMER");
    }
    @Override @Transactional(readOnly=true)
    public boolean isEligibleForCheckout(long verifiedUserId) {
        return hasAnyAssignedRole(verifiedUserId);
    }
    @Override @Transactional(readOnly=true)
    public boolean hasAnyAssignedRole(long verifiedUserId) {
        if (verifiedUserId<=0) return false;
        List<UserRole> roles=Objects.requireNonNull(userRoles.findAllByUserId(verifiedUserId));
        boolean eligible=false;
        for (UserRole assignment:roles) {
            if (assignment==null || !Objects.equals(assignment.getUserId(),verifiedUserId))
                throw new IllegalStateException("invalid role assignment ownership");
            Role role=Objects.requireNonNull(assignment.getRoleIdRef(),"role not loaded");
            if (!Objects.equals(role.getId(),assignment.getRoleId()))
                throw new IllegalStateException("invalid role mapping");
            if (role.getCode()!=null && !role.getCode().isBlank()) eligible=true;
        }
        return eligible;
    }
    private boolean hasAnyRole(long verifiedUserId, String allowedCode) {
        if (verifiedUserId<=0) return false;
        List<UserRole> assignments=Objects.requireNonNull(userRoles.findAllByUserId(verifiedUserId));
        boolean found=false;
        for (UserRole assignment:assignments) {
            if (assignment==null || !Objects.equals(assignment.getUserId(),verifiedUserId))
                throw new IllegalStateException("invalid role assignment ownership");
            Role role=Objects.requireNonNull(assignment.getRoleIdRef(),"role not loaded");
            if (!Objects.equals(role.getId(),assignment.getRoleId()))
                throw new IllegalStateException("invalid role mapping");
            if (allowedCode.equals(role.getCode())) found=true;
        }
        return found;
    }
}
