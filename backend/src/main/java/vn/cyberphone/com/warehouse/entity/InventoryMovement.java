package cyberphone.com.warehouse.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.returns.entity.ReturnInspection;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table InventoryMovement.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "InventoryMovement")
public class InventoryMovement {
    public InventoryMovement() {}

    @Id
    @SequenceGenerator(name = "inventory_movement_id_sequence", sequenceName = "dbo.Seq_InventoryMovement_Id", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "inventory_movement_id_sequence")
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "event_key", nullable = false, length = 120, columnDefinition = "VARCHAR(120)")
    private String eventKey;

    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "device_unit_id", nullable = true, columnDefinition = "BIGINT")
    private Long deviceUnitId;

    @Column(name = "receipt_item_id", nullable = true, columnDefinition = "BIGINT")
    private Long receiptItemId;

    @Column(name = "stock_receipt_device_id", nullable = true, columnDefinition = "BIGINT")
    private Long stockReceiptDeviceId;

    @Column(name = "order_item_id", nullable = true, columnDefinition = "BIGINT")
    private Long orderItemId;

    @Column(name = "return_inspection_id", nullable = true, columnDefinition = "BIGINT")
    private Long returnInspectionId;

    @Column(name = "movement_type", nullable = false, length = 40, columnDefinition = "VARCHAR(40)")
    private String movementType;

    @Column(name = "on_hand_delta", nullable = false, columnDefinition = "INT")
    private Integer onHandDelta;

    @Column(name = "reserved_delta", nullable = false, columnDefinition = "INT")
    private Integer reservedDelta;

    @Column(name = "performed_by", nullable = true, columnDefinition = "BIGINT")
    private Long performedBy;

    @Column(name = "note", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "device_unit_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private DeviceUnit deviceUnitIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "receipt_item_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private StockReceiptItem receiptItemIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "stock_receipt_device_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private StockReceiptDevice stockReceiptDeviceIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "order_item_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private OrderItem orderItemIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "return_inspection_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private ReturnInspection returnInspectionIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "performed_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser performedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEventKey() { return eventKey; }
    public void setEventKey(String eventKey) { this.eventKey = eventKey; }

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public Long getDeviceUnitId() { return deviceUnitId; }
    public void setDeviceUnitId(Long deviceUnitId) { this.deviceUnitId = deviceUnitId; }

    public Long getReceiptItemId() { return receiptItemId; }
    public void setReceiptItemId(Long receiptItemId) { this.receiptItemId = receiptItemId; }

    public Long getStockReceiptDeviceId() { return stockReceiptDeviceId; }
    public void setStockReceiptDeviceId(Long stockReceiptDeviceId) { this.stockReceiptDeviceId = stockReceiptDeviceId; }

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }

    public Long getReturnInspectionId() { return returnInspectionId; }
    public void setReturnInspectionId(Long returnInspectionId) { this.returnInspectionId = returnInspectionId; }

    public String getMovementType() { return movementType; }
    public void setMovementType(String movementType) { this.movementType = movementType; }

    public Integer getOnHandDelta() { return onHandDelta; }
    public void setOnHandDelta(Integer onHandDelta) { this.onHandDelta = onHandDelta; }

    public Integer getReservedDelta() { return reservedDelta; }
    public void setReservedDelta(Integer reservedDelta) { this.reservedDelta = reservedDelta; }

    public Long getPerformedBy() { return performedBy; }
    public void setPerformedBy(Long performedBy) { this.performedBy = performedBy; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public ProductVariant getVariantIdRef() { return variantIdRef; }
    public DeviceUnit getDeviceUnitIdRef() { return deviceUnitIdRef; }
    public StockReceiptItem getReceiptItemIdRef() { return receiptItemIdRef; }
    public StockReceiptDevice getStockReceiptDeviceIdRef() { return stockReceiptDeviceIdRef; }
    public OrderItem getOrderItemIdRef() { return orderItemIdRef; }
    public ReturnInspection getReturnInspectionIdRef() { return returnInspectionIdRef; }
    public AppUser getPerformedByRef() { return performedByRef; }
}
