package cyberphone.com.account.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table AuthSession.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "AuthSession")
public class AuthSession {
    public AuthSession() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "user_id", nullable = false, columnDefinition = "BIGINT")
    private Long userId;

    @Column(name = "session_public_id", nullable = false, columnDefinition = "UNIQUEIDENTIFIER")
    private UUID sessionPublicId;

    @Column(name = "refresh_token_hash", nullable = false, length = 64, columnDefinition = "CHAR(64)")
    private String refreshTokenHash;

    @Column(name = "rotation_counter", nullable = false, columnDefinition = "INT")
    private Integer rotationCounter = 0;

    @Column(name = "device_label", nullable = true, length = 120, columnDefinition = "NVARCHAR(120)")
    private String deviceLabel;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "last_rotated_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime lastRotatedAt;

    @Column(name = "last_used_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime lastUsedAt;

    @Column(name = "expires_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime expiresAt;

    @Column(name = "revoked_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime revokedAt;

    @Column(name = "revoke_reason", nullable = true, length = 40, columnDefinition = "VARCHAR(40)")
    private String revokeReason;

    @Version
    @Column(name = "version", nullable = false, columnDefinition = "INT")
    private Integer version = 0;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser userIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public UUID getSessionPublicId() { return sessionPublicId; }
    public void setSessionPublicId(UUID sessionPublicId) { this.sessionPublicId = sessionPublicId; }

    public String getRefreshTokenHash() { return refreshTokenHash; }
    public void setRefreshTokenHash(String refreshTokenHash) { this.refreshTokenHash = refreshTokenHash; }

    public Integer getRotationCounter() { return rotationCounter; }
    public void setRotationCounter(Integer rotationCounter) { this.rotationCounter = rotationCounter; }

    public String getDeviceLabel() { return deviceLabel; }
    public void setDeviceLabel(String deviceLabel) { this.deviceLabel = deviceLabel; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getLastRotatedAt() { return lastRotatedAt; }
    public void setLastRotatedAt(LocalDateTime lastRotatedAt) { this.lastRotatedAt = lastRotatedAt; }

    public LocalDateTime getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(LocalDateTime lastUsedAt) { this.lastUsedAt = lastUsedAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public LocalDateTime getRevokedAt() { return revokedAt; }
    public void setRevokedAt(LocalDateTime revokedAt) { this.revokedAt = revokedAt; }

    public String getRevokeReason() { return revokeReason; }
    public void setRevokeReason(String revokeReason) { this.revokeReason = revokeReason; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public AppUser getUserIdRef() { return userIdRef; }
}
