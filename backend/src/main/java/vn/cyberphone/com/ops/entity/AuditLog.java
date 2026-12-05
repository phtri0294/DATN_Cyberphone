package cyberphone.com.ops.entity;


import cyberphone.com.account.entity.AppUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table AuditLog.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "AuditLog")
public class AuditLog {
    protected AuditLog() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "actor_user_id", nullable = true, columnDefinition = "BIGINT")
    private Long actorUserId;

    @Column(name = "action", nullable = false, length = 100, columnDefinition = "VARCHAR(100)")
    private String action;

    @Column(name = "target_type", nullable = false, length = 60, columnDefinition = "VARCHAR(60)")
    private String targetType;

    @Column(name = "target_id", nullable = false, columnDefinition = "BIGINT")
    private Long targetId;

    @Column(name = "old_value", nullable = true, columnDefinition = "NVARCHAR(MAX)")
    private String oldValue;

    @Column(name = "new_value", nullable = true, columnDefinition = "NVARCHAR(MAX)")
    private String newValue;

    @Column(name = "reason", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Column(name = "correlation_id", nullable = true, length = 120, columnDefinition = "VARCHAR(120)")
    private String correlationId;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "actor_user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser actorUserIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getActorUserId() { return actorUserId; }
    public void setActorUserId(Long actorUserId) { this.actorUserId = actorUserId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }

    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }

    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public AppUser getActorUserIdRef() { return actorUserIdRef; }
}
