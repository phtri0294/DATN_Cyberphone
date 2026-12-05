package cyberphone.com.warehouse.entity;


import cyberphone.com.account.entity.AppUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table StockReceiptDevice.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "StockReceiptDevice")
public class StockReceiptDevice {
    public StockReceiptDevice() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "receipt_item_id", nullable = false, columnDefinition = "BIGINT")
    private Long receiptItemId;

    @Column(name = "device_unit_id", nullable = false, columnDefinition = "BIGINT")
    private Long deviceUnitId;

    @Column(name = "link_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String linkStatus;

    @Column(name = "linked_by", nullable = false, columnDefinition = "BIGINT")
    private Long linkedBy;

    @Column(name = "linked_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime linkedAt;

    @Column(name = "confirmed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime confirmedAt;

    @Column(name = "voided_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime voidedAt;

    @Column(name = "note", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receipt_item_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private StockReceiptItem receiptItemIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_unit_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private DeviceUnit deviceUnitIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "linked_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser linkedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReceiptItemId() { return receiptItemId; }
    public void setReceiptItemId(Long receiptItemId) { this.receiptItemId = receiptItemId; }

    public Long getDeviceUnitId() { return deviceUnitId; }
    public void setDeviceUnitId(Long deviceUnitId) { this.deviceUnitId = deviceUnitId; }

    public String getLinkStatus() { return linkStatus; }
    public void setLinkStatus(String linkStatus) { this.linkStatus = linkStatus; }

    public Long getLinkedBy() { return linkedBy; }
    public void setLinkedBy(Long linkedBy) { this.linkedBy = linkedBy; }

    public LocalDateTime getLinkedAt() { return linkedAt; }
    public void setLinkedAt(LocalDateTime linkedAt) { this.linkedAt = linkedAt; }

    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }

    public LocalDateTime getVoidedAt() { return voidedAt; }
    public void setVoidedAt(LocalDateTime voidedAt) { this.voidedAt = voidedAt; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public StockReceiptItem getReceiptItemIdRef() { return receiptItemIdRef; }
    public DeviceUnit getDeviceUnitIdRef() { return deviceUnitIdRef; }
    public AppUser getLinkedByRef() { return linkedByRef; }
}
