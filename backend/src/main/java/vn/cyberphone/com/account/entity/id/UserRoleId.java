package cyberphone.com.account.entity.id;

import java.io.Serializable;
import java.util.Objects;

public class UserRoleId implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long userId;
    private Long roleId;

    public UserRoleId() {}

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof UserRoleId other)) return false;
        return Objects.equals(userId, other.userId) && Objects.equals(roleId, other.roleId);
    }
    @Override public int hashCode() { return Objects.hash(userId, roleId); }
}
