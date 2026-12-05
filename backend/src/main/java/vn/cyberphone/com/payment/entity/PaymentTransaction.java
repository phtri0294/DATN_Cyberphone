package cyberphone.com.payment.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.order.entity.SalesOrder;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table PaymentTransaction.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "PaymentTransaction")
public class PaymentTransaction {
    public PaymentTransaction() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "transaction_code", nullable = false, length = 60, columnDefinition = "VARCHAR(60)")
    private String transactionCode;

    @Column(name = "order_id", nullable = true, columnDefinition = "BIGINT")
    private Long orderId;

    @Column(name = "payment_method", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String paymentMethod;

    @Column(name = "payment_source", nullable = true, length = 100, columnDefinition = "VARCHAR(100)")
    private String paymentSource;

    @Column(name = "external_reference", nullable = true, length = 150, columnDefinition = "VARCHAR(150)")
    private String externalReference;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal amount;

    @Column(name = "applied_amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal appliedAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String status;

    @Column(name = "reconciliation_status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String reconciliationStatus;

    @Column(name = "reconciliation_reason", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String reconciliationReason;

    @Column(name = "bank_received_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime bankReceivedAt;

    @Column(name = "confirmed_by", nullable = true, columnDefinition = "BIGINT")
    private Long confirmedBy;

    @Column(name = "confirmed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime confirmedAt;

    @Column(name = "evidence_reference", nullable = true, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String evidenceReference;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "order_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private SalesOrder orderIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "confirmed_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser confirmedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransactionCode() { return transactionCode; }
    public void setTransactionCode(String transactionCode) { this.transactionCode = transactionCode; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getPaymentSource() { return paymentSource; }
    public void setPaymentSource(String paymentSource) { this.paymentSource = paymentSource; }

    public String getExternalReference() { return externalReference; }
    public void setExternalReference(String externalReference) { this.externalReference = externalReference; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getAppliedAmount() { return appliedAmount; }
    public void setAppliedAmount(BigDecimal appliedAmount) { this.appliedAmount = appliedAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReconciliationStatus() { return reconciliationStatus; }
    public void setReconciliationStatus(String reconciliationStatus) { this.reconciliationStatus = reconciliationStatus; }

    public String getReconciliationReason() { return reconciliationReason; }
    public void setReconciliationReason(String reconciliationReason) { this.reconciliationReason = reconciliationReason; }

    public LocalDateTime getBankReceivedAt() { return bankReceivedAt; }
    public void setBankReceivedAt(LocalDateTime bankReceivedAt) { this.bankReceivedAt = bankReceivedAt; }

    public Long getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(Long confirmedBy) { this.confirmedBy = confirmedBy; }

    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }

    public String getEvidenceReference() { return evidenceReference; }
    public void setEvidenceReference(String evidenceReference) { this.evidenceReference = evidenceReference; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public SalesOrder getOrderIdRef() { return orderIdRef; }
    public AppUser getConfirmedByRef() { return confirmedByRef; }
}
