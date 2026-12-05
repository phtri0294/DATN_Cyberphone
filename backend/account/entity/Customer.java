package cyberphone.com.account.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table Customer.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "Customer")
public class Customer {
    public Customer() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "user_id", nullable = true, columnDefinition = "BIGINT")
    private Long userId;

    @Column(name = "full_name", nullable = false, length = 150, columnDefinition = "NVARCHAR(150)")
    private String fullName;

    @Column(name = "phone", nullable = true, length = 20, columnDefinition = "VARCHAR(20)")
    private String phone;

    @Column(name = "email", nullable = true, length = 254, columnDefinition = "VARCHAR(254)")
    private String email;

    @Column(name = "auto_tier", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String autoTier = "NORMAL";

    @Column(name = "manual_tier_override", nullable = true, length = 20, columnDefinition = "VARCHAR(20)")
    private String manualTierOverride;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser userIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAutoTier() { return autoTier; }
    public void setAutoTier(String autoTier) { this.autoTier = autoTier; }

    public String getManualTierOverride() { return manualTierOverride; }
    public void setManualTierOverride(String manualTierOverride) { this.manualTierOverride = manualTierOverride; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public AppUser getUserIdRef() { return userIdRef; }
}
