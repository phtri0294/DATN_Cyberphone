package cyberphone.com.warehouse.entity;


import cyberphone.com.catalog.entity.ProductVariant;
import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table StockReceiptItem.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "StockReceiptItem")
public class StockReceiptItem {
    public StockReceiptItem() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "receipt_id", nullable = false, columnDefinition = "BIGINT")
    private Long receiptId;

    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "quantity", nullable = false, columnDefinition = "INT")
    private Integer quantity;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal unitCost;

    @Column(name = "note", nullable = true, length = 255, columnDefinition = "NVARCHAR(255)")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receipt_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private StockReceipt receiptIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReceiptId() { return receiptId; }
    public void setReceiptId(Long receiptId) { this.receiptId = receiptId; }

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public StockReceipt getReceiptIdRef() { return receiptIdRef; }
    public ProductVariant getVariantIdRef() { return variantIdRef; }
}
