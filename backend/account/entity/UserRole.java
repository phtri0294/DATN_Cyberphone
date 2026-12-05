package cyberphone.com.account.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import cyberphone.com.account.entity.id.UserRoleId;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table UserRole.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "UserRole")
@IdClass(UserRoleId.class)
public class UserRole {
    public UserRole() {}

    @Id
    @Column(name = "user_id", nullable = false, columnDefinition = "BIGINT")
    private Long userId;

    @Id
    @Column(name = "role_id", nullable = false, columnDefinition = "BIGINT")
    private Long roleId;

    @Column(name = "assigned_by", nullable = true, columnDefinition = "BIGINT")
    private Long assignedBy;

    @Column(name = "assigned_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime assignedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser userIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Role roleIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "assigned_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser assignedByRef;

    public static UserRole create(Long userId, Long roleId, Long assignedBy, java.time.LocalDateTime now) {
        UserRole value = new UserRole();
        value.userId = userId;
        value.roleId = roleId;
        value.assignedBy = assignedBy;
        value.assignedAt = now;
        return value;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Long assignedBy) { this.assignedBy = assignedBy; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public AppUser getUserIdRef() { return userIdRef; }
    public Role getRoleIdRef() { return roleIdRef; }
    public AppUser getAssignedByRef() { return assignedByRef; }
}
