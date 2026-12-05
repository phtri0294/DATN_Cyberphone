package cyberphone.com.payment.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.returns.entity.ReturnRequest;
import cyberphone.com.order.entity.SalesOrder;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table Refund.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "Refund")
public class Refund {
    protected Refund() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "refund_code", nullable = false, length = 60, columnDefinition = "VARCHAR(60)")
    private String refundCode;

    @Column(name = "request_key", nullable = false, length = 120, columnDefinition = "VARCHAR(120)")
    private String requestKey;

    @Column(name = "payment_transaction_id", nullable = false, columnDefinition = "BIGINT")
    private Long paymentTransactionId;

    @Column(name = "order_id", nullable = true, columnDefinition = "BIGINT")
    private Long orderId;

    @Column(name = "return_request_id", nullable = true, columnDefinition = "BIGINT")
    private Long returnRequestId;

    @Column(name = "refund_reason", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String refundReason;

    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal requestedAmount;

    @Column(name = "approved_amount", nullable = true, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal approvedAmount;

    @Column(name = "executed_amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal executedAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String status;

    @Column(name = "requested_by", nullable = false, columnDefinition = "BIGINT")
    private Long requestedBy;

    @Column(name = "approved_by", nullable = true, columnDefinition = "BIGINT")
    private Long approvedBy;

    @Column(name = "approved_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime approvedAt;

    @Column(name = "approval_reason", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String approvalReason;

    @Column(name = "recorded_by", nullable = true, columnDefinition = "BIGINT")
    private Long recordedBy;

    @Column(name = "recorded_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime recordedAt;

    @Column(name = "refund_method", nullable = true, length = 30, columnDefinition = "VARCHAR(30)")
    private String refundMethod;

    @Column(name = "due_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime dueAt;

    @Column(name = "transfer_reference", nullable = true, length = 150, columnDefinition = "VARCHAR(150)")
    private String transferReference;

    @Column(name = "evidence_reference", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String evidenceReference;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_transaction_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private PaymentTransaction paymentTransactionIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "order_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private SalesOrder orderIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "return_request_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private ReturnRequest returnRequestIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser requestedByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "approved_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser approvedByRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "recorded_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser recordedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRefundCode() { return refundCode; }
    public void setRefundCode(String refundCode) { this.refundCode = refundCode; }

    public String getRequestKey() { return requestKey; }
    public void setRequestKey(String requestKey) { this.requestKey = requestKey; }

    public Long getPaymentTransactionId() { return paymentTransactionId; }
    public void setPaymentTransactionId(Long paymentTransactionId) { this.paymentTransactionId = paymentTransactionId; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Long getReturnRequestId() { return returnRequestId; }
    public void setReturnRequestId(Long returnRequestId) { this.returnRequestId = returnRequestId; }

    public String getRefundReason() { return refundReason; }
    public void setRefundReason(String refundReason) { this.refundReason = refundReason; }

    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }

    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public void setApprovedAmount(BigDecimal approvedAmount) { this.approvedAmount = approvedAmount; }

    public BigDecimal getExecutedAmount() { return executedAmount; }
    public void setExecutedAmount(BigDecimal executedAmount) { this.executedAmount = executedAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getRequestedBy() { return requestedBy; }
    public void setRequestedBy(Long requestedBy) { this.requestedBy = requestedBy; }

    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getApprovalReason() { return approvalReason; }
    public void setApprovalReason(String approvalReason) { this.approvalReason = approvalReason; }

    public Long getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Long recordedBy) { this.recordedBy = recordedBy; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }

    public String getRefundMethod() { return refundMethod; }
    public void setRefundMethod(String refundMethod) { this.refundMethod = refundMethod; }

    public LocalDateTime getDueAt() { return dueAt; }
    public void setDueAt(LocalDateTime dueAt) { this.dueAt = dueAt; }

    public String getTransferReference() { return transferReference; }
    public void setTransferReference(String transferReference) { this.transferReference = transferReference; }

    public String getEvidenceReference() { return evidenceReference; }
    public void setEvidenceReference(String evidenceReference) { this.evidenceReference = evidenceReference; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public PaymentTransaction getPaymentTransactionIdRef() { return paymentTransactionIdRef; }
    public SalesOrder getOrderIdRef() { return orderIdRef; }
    public ReturnRequest getReturnRequestIdRef() { return returnRequestIdRef; }
    public AppUser getRequestedByRef() { return requestedByRef; }
    public AppUser getApprovedByRef() { return approvedByRef; }
    public AppUser getRecordedByRef() { return recordedByRef; }
}
