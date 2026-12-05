package cyberphone.com.account.entity.id;

import java.io.Serializable;
import java.util.Objects;

public class RolePermissionId implements Serializable {
    private Long roleId;
    private String permissionCode;

    public RolePermissionId() {}

    public RolePermissionId(Long roleId, String permissionCode) {
        this.roleId = roleId;
        this.permissionCode = permissionCode;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RolePermissionId that)) return false;
        return Objects.equals(roleId, that.roleId) && Objects.equals(permissionCode, that.permissionCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roleId, permissionCode);
    }
}
