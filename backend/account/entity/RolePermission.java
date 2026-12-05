package cyberphone.com.account.entity;

import cyberphone.com.account.entity.id.RolePermissionId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "RolePermission")
@IdClass(RolePermissionId.class)
public class RolePermission {
    protected RolePermission() {}

    public RolePermission(Long roleId, String permissionCode, boolean granted) {
        this.roleId = roleId;
        this.permissionCode = permissionCode;
        this.granted = granted;
    }

    @Id
    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Id
    @Column(name = "permission_code", nullable = false, length = 50)
    private String permissionCode;

    @Column(name = "granted", nullable = false)
    private boolean granted;

    public Long getRoleId() { return roleId; }
    public String getPermissionCode() { return permissionCode; }
    public boolean isGranted() { return granted; }
    public void setGranted(boolean granted) { this.granted = granted; }
}
