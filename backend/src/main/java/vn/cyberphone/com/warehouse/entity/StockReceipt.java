package cyberphone.com.warehouse.entity;


import cyberphone.com.account.entity.AppUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table StockReceipt.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "StockReceipt")
public class StockReceipt {
    public StockReceipt() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "receipt_code", nullable = false, length = 50, columnDefinition = "VARCHAR(50)")
    private String receiptCode;

    @Column(name = "supplier_id", nullable = false, columnDefinition = "BIGINT")
    private Long supplierId;

    @Column(name = "status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String status;

    @Column(name = "note", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @Column(name = "created_by", nullable = false, columnDefinition = "BIGINT")
    private Long createdBy;

    @Column(name = "confirmed_by", nullable = true, columnDefinition = "BIGINT")
    private Long confirmedBy;

    @Column(name = "confirmed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime confirmedAt;

    @Column(name = "void_approved_by", nullable = true, columnDefinition = "BIGINT")
    private Long voidApprovedBy;

    @Column(name = "void_reason", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String voidReason;

    @Column(name = "voided_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime voidedAt;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Supplier supplierIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser createdByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "confirmed_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser confirmedByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "void_approved_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser voidApprovedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReceiptCode() { return receiptCode; }
    public void setReceiptCode(String receiptCode) { this.receiptCode = receiptCode; }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public Long getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(Long confirmedBy) { this.confirmedBy = confirmedBy; }

    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }

    public Long getVoidApprovedBy() { return voidApprovedBy; }
    public void setVoidApprovedBy(Long voidApprovedBy) { this.voidApprovedBy = voidApprovedBy; }

    public String getVoidReason() { return voidReason; }
    public void setVoidReason(String voidReason) { this.voidReason = voidReason; }

    public LocalDateTime getVoidedAt() { return voidedAt; }
    public void setVoidedAt(LocalDateTime voidedAt) { this.voidedAt = voidedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Supplier getSupplierIdRef() { return supplierIdRef; }
    public AppUser getCreatedByRef() { return createdByRef; }
    public AppUser getConfirmedByRef() { return confirmedByRef; }
    public AppUser getVoidApprovedByRef() { return voidApprovedByRef; }
}
