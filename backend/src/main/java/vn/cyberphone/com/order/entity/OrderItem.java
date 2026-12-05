package cyberphone.com.order.entity;


import cyberphone.com.warehouse.entity.DeviceUnit;
import cyberphone.com.catalog.entity.ProductVariant;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table OrderItem.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "OrderItem")
public class OrderItem {
    public OrderItem() {}

    @Id
    @SequenceGenerator(name = "order_item_id_sequence", sequenceName = "dbo.Seq_OrderItem_Id", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_item_id_sequence")
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "order_id", nullable = false, columnDefinition = "BIGINT")
    private Long orderId;

    @Column(name = "variant_id", nullable = false, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "device_unit_id", nullable = true, columnDefinition = "BIGINT")
    private Long deviceUnitId;

    @Column(name = "product_name_snapshot", nullable = false, length = 200, columnDefinition = "NVARCHAR(200)")
    private String productNameSnapshot;

    @Column(name = "sku_code_snapshot", nullable = false, length = 80, columnDefinition = "VARCHAR(80)")
    private String skuCodeSnapshot;

    @Column(name = "variant_snapshot", nullable = false, length = 500, columnDefinition = "NVARCHAR(500)")
    private String variantSnapshot;

    @Column(name = "device_condition_snapshot", nullable = true, length = 20, columnDefinition = "VARCHAR(20)")
    private String deviceConditionSnapshot;

    @Column(name = "quantity", nullable = false, columnDefinition = "INT")
    private Integer quantity;

    @Column(name = "unit_list_price", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal unitListPrice;

    @Column(name = "unit_selling_price", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal unitSellingPrice;

    @Column(name = "sku_discount_total", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal skuDiscountTotal;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal lineTotal;

    @Column(name = "reservation_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String reservationStatus;

    @Column(name = "allocation_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String allocationStatus;

    @Column(name = "reserved_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime reservedAt;

    @Column(name = "reservation_consumed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime reservationConsumedAt;

    @Column(name = "reservation_released_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime reservationReleasedAt;

    @Column(name = "assigned_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime assignedAt;

    @Column(name = "handed_over_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime handedOverAt;

    @Column(name = "returned_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime returnedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private SalesOrder orderIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private ProductVariant variantIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "device_unit_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private DeviceUnit deviceUnitIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public Long getDeviceUnitId() { return deviceUnitId; }
    public void setDeviceUnitId(Long deviceUnitId) { this.deviceUnitId = deviceUnitId; }

    public String getProductNameSnapshot() { return productNameSnapshot; }
    public void setProductNameSnapshot(String productNameSnapshot) { this.productNameSnapshot = productNameSnapshot; }

    public String getSkuCodeSnapshot() { return skuCodeSnapshot; }
    public void setSkuCodeSnapshot(String skuCodeSnapshot) { this.skuCodeSnapshot = skuCodeSnapshot; }

    public String getVariantSnapshot() { return variantSnapshot; }
    public void setVariantSnapshot(String variantSnapshot) { this.variantSnapshot = variantSnapshot; }

    public String getDeviceConditionSnapshot() { return deviceConditionSnapshot; }
    public void setDeviceConditionSnapshot(String deviceConditionSnapshot) { this.deviceConditionSnapshot = deviceConditionSnapshot; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getUnitListPrice() { return unitListPrice; }
    public void setUnitListPrice(BigDecimal unitListPrice) { this.unitListPrice = unitListPrice; }

    public BigDecimal getUnitSellingPrice() { return unitSellingPrice; }
    public void setUnitSellingPrice(BigDecimal unitSellingPrice) { this.unitSellingPrice = unitSellingPrice; }

    public BigDecimal getSkuDiscountTotal() { return skuDiscountTotal; }
    public void setSkuDiscountTotal(BigDecimal skuDiscountTotal) { this.skuDiscountTotal = skuDiscountTotal; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }

    public String getReservationStatus() { return reservationStatus; }
    public void setReservationStatus(String reservationStatus) { this.reservationStatus = reservationStatus; }

    public String getAllocationStatus() { return allocationStatus; }
    public void setAllocationStatus(String allocationStatus) { this.allocationStatus = allocationStatus; }

    public LocalDateTime getReservedAt() { return reservedAt; }
    public void setReservedAt(LocalDateTime reservedAt) { this.reservedAt = reservedAt; }

    public LocalDateTime getReservationConsumedAt() { return reservationConsumedAt; }
    public void setReservationConsumedAt(LocalDateTime reservationConsumedAt) { this.reservationConsumedAt = reservationConsumedAt; }

    public LocalDateTime getReservationReleasedAt() { return reservationReleasedAt; }
    public void setReservationReleasedAt(LocalDateTime reservationReleasedAt) { this.reservationReleasedAt = reservationReleasedAt; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public LocalDateTime getHandedOverAt() { return handedOverAt; }
    public void setHandedOverAt(LocalDateTime handedOverAt) { this.handedOverAt = handedOverAt; }

    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }

    public SalesOrder getOrderIdRef() { return orderIdRef; }
    public ProductVariant getVariantIdRef() { return variantIdRef; }
    public DeviceUnit getDeviceUnitIdRef() { return deviceUnitIdRef; }
}
