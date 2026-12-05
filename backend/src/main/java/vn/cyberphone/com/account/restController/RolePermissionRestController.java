package cyberphone.com.account.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.RolePermissionService;
import cyberphone.com.account.service.RolePermissionService.Change;
import cyberphone.com.common.dto.Envelope;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class RolePermissionRestController {
    private final RequestAccess access;
    private final RolePermissionService permissions;

    public RolePermissionRestController(RequestAccess access, RolePermissionService permissions) {
        this.access = access;
        this.permissions = permissions;
    }

    private void guard(String authorization) {
        access.require(authorization, "ADMIN");
        access.requirePermission(authorization, "PERMISSION_MANAGE");
    }

    @GetMapping("/permissions/matrix")
    public Envelope<RolePermissionService.Matrix> matrix(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        guard(authorization);
        return new Envelope<>(permissions.matrix());
    }

    @GetMapping("/roles/{roleId}/permissions")
    public Envelope<List<RolePermissionService.Grant>> grants(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long roleId) {
        guard(authorization);
        return new Envelope<>(permissions.grants(roleId));
    }

    @PutMapping("/permissions")
    public ResponseEntity<Void> update(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody List<Change> changes) {
        guard(authorization);
        permissions.update(changes);
        return ResponseEntity.noContent().build();
    }
}
