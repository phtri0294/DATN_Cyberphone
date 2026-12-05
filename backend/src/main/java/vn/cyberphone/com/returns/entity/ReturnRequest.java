package cyberphone.com.returns.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.order.entity.SalesOrder;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ReturnRequest.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ReturnRequest")
public class ReturnRequest {
    protected ReturnRequest() {}

    public static ReturnRequest create(long id, String code, long orderId, long createdBy,
            String reason, LocalDateTime now) {
        ReturnRequest request = new ReturnRequest();
        request.id = id; request.returnCode = code; request.orderId = orderId;
        request.createdBy = createdBy; request.reason = reason; request.status = "REQUESTED";
        request.requestedAt = now; request.createdAt = now; request.updatedAt = now;
        return request;
    }

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "return_code", nullable = false, length = 60, columnDefinition = "VARCHAR(60)")
    private String returnCode;

    @Column(name = "order_id", nullable = false, columnDefinition = "BIGINT")
    private Long orderId;

    @Column(name = "created_by", nullable = false, columnDefinition = "BIGINT")
    private Long createdBy;

    @Column(name = "reason", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Column(name = "status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String status;

    @Column(name = "requested_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime requestedAt;

    @Column(name = "received_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime receivedAt;

    @Column(name = "approved_by", nullable = true, columnDefinition = "BIGINT")
    private Long approvedBy;

    @Column(name = "approved_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime approvedAt;

    @Column(name = "approval_reason", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String approvalReason;

    @Column(name = "refund_due_amount", nullable = true, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal refundDueAmount;

    @Column(name = "completed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime completedAt;

    @Column(name = "rejected_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime rejectedAt;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private SalesOrder orderIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser createdByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "approved_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser approvedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReturnCode() { return returnCode; }
    public void setReturnCode(String returnCode) { this.returnCode = returnCode; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }

    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }

    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getApprovalReason() { return approvalReason; }
    public void setApprovalReason(String approvalReason) { this.approvalReason = approvalReason; }

    public BigDecimal getRefundDueAmount() { return refundDueAmount; }
    public void setRefundDueAmount(BigDecimal refundDueAmount) { this.refundDueAmount = refundDueAmount; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public LocalDateTime getRejectedAt() { return rejectedAt; }
    public void setRejectedAt(LocalDateTime rejectedAt) { this.rejectedAt = rejectedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public SalesOrder getOrderIdRef() { return orderIdRef; }
    public AppUser getCreatedByRef() { return createdByRef; }
    public AppUser getApprovedByRef() { return approvedByRef; }
}
