package cyberphone.com.warehouse.entity;


import cyberphone.com.catalog.entity.ProductVariant;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table InventoryBalance.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "InventoryBalance")
public class InventoryBalance {
    public InventoryBalance() {}

    @Id
    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "on_hand", nullable = false, columnDefinition = "INT")
    private Integer onHand = 0;

    @Column(name = "reserved", nullable = false, columnDefinition = "INT")
    private Integer reserved = 0;

    @Version
    @Column(name = "version", nullable = false, columnDefinition = "INT")
    private Integer version = 0;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public Integer getOnHand() { return onHand; }
    public void setOnHand(Integer onHand) { this.onHand = onHand; }

    public Integer getReserved() { return reserved; }
    public void setReserved(Integer reserved) { this.reserved = reserved; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public ProductVariant getVariantIdRef() { return variantIdRef; }
}
