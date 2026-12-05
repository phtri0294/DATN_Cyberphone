package cyberphone.com.warehouse.entity;


import cyberphone.com.catalog.entity.ProductVariant;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table DeviceUnit.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "DeviceUnit")
public class DeviceUnit {
    public DeviceUnit() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "imei", nullable = false, length = 15, columnDefinition = "VARCHAR(15)")
    private String imei;

    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String status;

    @Column(name = "condition_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String conditionStatus;

    @Column(name = "condition_note", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String conditionNote;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getImei() { return imei; }
    public void setImei(String imei) { this.imei = imei; }

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getConditionStatus() { return conditionStatus; }
    public void setConditionStatus(String conditionStatus) { this.conditionStatus = conditionStatus; }

    public String getConditionNote() { return conditionNote; }
    public void setConditionNote(String conditionNote) { this.conditionNote = conditionNote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public ProductVariant getVariantIdRef() { return variantIdRef; }
}
