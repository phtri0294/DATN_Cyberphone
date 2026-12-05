package cyberphone.com.account.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.RolePermissionService;
import cyberphone.com.common.dto.Envelope;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MePermissionsRestController {
    private final RequestAccess access;
    private final RolePermissionService permissions;

    public MePermissionsRestController(RequestAccess access, RolePermissionService permissions) {
        this.access = access;
        this.permissions = permissions;
    }

    @GetMapping("/api/v1/me/permissions")
    public Envelope<List<String>> currentPermissions(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return new Envelope<>(permissions.permissionsForUser(access.self(authorization)));
    }
}
