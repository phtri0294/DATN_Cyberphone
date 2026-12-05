package cyberphone.com.account.service;

import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.repository.UserRoleRepository;
import cyberphone.com.account.repository.RolePermissionRepository;
import cyberphone.com.security.integration.AccessRequestGate;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Mandatory signed-JWT + database session + current RBAC gate for CODE0072 routes. */
@Service
public class RequestAccess {
    private final AccessRequestGate gate;
    private final UserRoleRepository roles;
    private final RolePermissionRepository permissions;
    public RequestAccess(AccessRequestGate gate, UserRoleRepository roles, RolePermissionRepository permissions) {
        this.gate=gate;this.roles=roles;this.permissions=permissions;
    }
    public long self(String header) { return verifiedPrincipal(header).userId(); }
    public long require(String header, String... codes) {
        return requirePrincipal(header,codes).userId();
    }
    /** JWT proof is never reconstructed from a client-supplied user ID. */
    public AccessRequestGate.Principal requirePrincipal(String header, String... codes) {
        AccessRequestGate.Principal principal=verifiedPrincipal(header);
        long id=principal.userId();
        List<UserRole> assignments=roles.findAllByUserId(id);
        if (assignments==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        boolean allowed=assignments.stream().anyMatch(a->a!=null && a.getRoleIdRef()!=null
                && Arrays.stream(codes).anyMatch(c->c.equalsIgnoreCase(a.getRoleIdRef().getCode())));
        if(!allowed) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return principal;
    }
    public long requirePermission(String header, String permissionCode) {
        return requirePermissionPrincipal(header,permissionCode).userId();
    }
    public AccessRequestGate.Principal requirePermissionPrincipal(String header, String permissionCode) {
        if (!RolePermissionService.knownPermission(permissionCode))
            throw new IllegalArgumentException("Unknown permission code");
        AccessRequestGate.Principal principal=verifiedPrincipal(header);
        List<UserRole> assignments=roles.findAllByUserId(principal.userId());
        if (assignments==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        List<Long> roleIds=assignments.stream().filter(a->a!=null && a.getRoleId()!=null)
                .map(UserRole::getRoleId).distinct().toList();
        if (roleIds.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!permissions.existsByRoleIdInAndPermissionCodeAndGrantedTrue(roleIds,permissionCode))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return principal;
    }
    private AccessRequestGate.Principal verifiedPrincipal(String header) {
        if (header==null || !header.matches("(?i)Bearer [A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        AccessRequestGate.Result result=gate.evaluate(header.substring(7), Instant.now());
        if(result.outcome()==AccessRequestGate.Outcome.BLOCKED_BACKEND_FAILURE)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        if(!result.canProceedToRbac()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return result.principal();
    }
}
