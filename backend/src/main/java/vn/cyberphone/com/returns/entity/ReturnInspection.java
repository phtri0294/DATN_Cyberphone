package cyberphone.com.returns.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.warehouse.entity.DeviceUnit;
import cyberphone.com.order.entity.OrderItem;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ReturnInspection.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ReturnInspection")
public class ReturnInspection {
    protected ReturnInspection() {}

    public static ReturnInspection create(long id, String source, Long returnRequestId,
            long orderItemId, Long deviceUnitId, int receivedQuantity, int resalableQuantity,
            String status, String condition, Long receivedBy, Long inspectedBy,
            LocalDateTime inspectedAt, String note, LocalDateTime createdAt) {
        ReturnInspection inspection = new ReturnInspection();
        inspection.id = id; inspection.inspectionSource = source;
        inspection.returnRequestId = returnRequestId; inspection.orderItemId = orderItemId;
        inspection.deviceUnitId = deviceUnitId; inspection.receivedQuantity = receivedQuantity;
        inspection.resalableQuantity = resalableQuantity; inspection.inspectionStatus = status;
        inspection.conditionAfterInspection = condition; inspection.receivedBy = receivedBy;
        inspection.inspectedBy = inspectedBy; inspection.inspectedAt = inspectedAt;
        inspection.createdAt = createdAt; inspection.note = note;
        return inspection;
    }

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "inspection_source", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String inspectionSource;

    @Column(name = "return_request_id", nullable = true, columnDefinition = "BIGINT")
    private Long returnRequestId;

    @Column(name = "order_item_id", nullable = false, columnDefinition = "BIGINT")
    private Long orderItemId;

    @Column(name = "device_unit_id", nullable = true, columnDefinition = "BIGINT")
    private Long deviceUnitId;

    @Column(name = "received_quantity", nullable = false, columnDefinition = "INT")
    private Integer receivedQuantity;

    @Column(name = "resalable_quantity", nullable = false, columnDefinition = "INT")
    private Integer resalableQuantity;

    @Column(name = "inspection_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String inspectionStatus;

    @Column(name = "condition_after_inspection", nullable = true, length = 20, columnDefinition = "VARCHAR(20)")
    private String conditionAfterInspection;

    @Column(name = "received_by", nullable = true, columnDefinition = "BIGINT")
    private Long receivedBy;

    @Column(name = "inspected_by", nullable = true, columnDefinition = "BIGINT")
    private Long inspectedBy;

    @Column(name = "inspected_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime inspectedAt;

    @Column(name = "restocked_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime restockedAt;

    @Column(name = "returned_to_customer_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime returnedToCustomerAt;

    @Column(name = "note", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "return_request_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private ReturnRequest returnRequestIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private OrderItem orderItemIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "device_unit_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private DeviceUnit deviceUnitIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "received_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser receivedByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "inspected_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser inspectedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getInspectionSource() { return inspectionSource; }
    public void setInspectionSource(String inspectionSource) { this.inspectionSource = inspectionSource; }

    public Long getReturnRequestId() { return returnRequestId; }
    public void setReturnRequestId(Long returnRequestId) { this.returnRequestId = returnRequestId; }

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }

    public Long getDeviceUnitId() { return deviceUnitId; }
    public void setDeviceUnitId(Long deviceUnitId) { this.deviceUnitId = deviceUnitId; }

    public Integer getReceivedQuantity() { return receivedQuantity; }
    public void setReceivedQuantity(Integer receivedQuantity) { this.receivedQuantity = receivedQuantity; }

    public Integer getResalableQuantity() { return resalableQuantity; }
    public void setResalableQuantity(Integer resalableQuantity) { this.resalableQuantity = resalableQuantity; }

    public String getInspectionStatus() { return inspectionStatus; }
    public void setInspectionStatus(String inspectionStatus) { this.inspectionStatus = inspectionStatus; }

    public String getConditionAfterInspection() { return conditionAfterInspection; }
    public void setConditionAfterInspection(String conditionAfterInspection) { this.conditionAfterInspection = conditionAfterInspection; }

    public Long getReceivedBy() { return receivedBy; }
    public void setReceivedBy(Long receivedBy) { this.receivedBy = receivedBy; }

    public Long getInspectedBy() { return inspectedBy; }
    public void setInspectedBy(Long inspectedBy) { this.inspectedBy = inspectedBy; }

    public LocalDateTime getInspectedAt() { return inspectedAt; }
    public void setInspectedAt(LocalDateTime inspectedAt) { this.inspectedAt = inspectedAt; }

    public LocalDateTime getRestockedAt() { return restockedAt; }
    public void setRestockedAt(LocalDateTime restockedAt) { this.restockedAt = restockedAt; }

    public LocalDateTime getReturnedToCustomerAt() { return returnedToCustomerAt; }
    public void setReturnedToCustomerAt(LocalDateTime returnedToCustomerAt) { this.returnedToCustomerAt = returnedToCustomerAt; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public ReturnRequest getReturnRequestIdRef() { return returnRequestIdRef; }
    public OrderItem getOrderItemIdRef() { return orderItemIdRef; }
    public DeviceUnit getDeviceUnitIdRef() { return deviceUnitIdRef; }
    public AppUser getReceivedByRef() { return receivedByRef; }
    public AppUser getInspectedByRef() { return inspectedByRef; }
}
