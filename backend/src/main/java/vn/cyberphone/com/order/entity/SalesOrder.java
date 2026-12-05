package cyberphone.com.order.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.Customer;
import cyberphone.com.discount.entity.Discount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table SalesOrder.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "SalesOrder")
public class SalesOrder {
    public SalesOrder() {}

    @Id
    @SequenceGenerator(name = "sales_order_id_sequence", sequenceName = "dbo.Seq_SalesOrder_Id", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sales_order_id_sequence")
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "order_code", nullable = false, length = 50, columnDefinition = "VARCHAR(50)")
    private String orderCode;

    @Column(name = "request_key", nullable = false, length = 120, columnDefinition = "VARCHAR(120)")
    private String requestKey;

    @Column(name = "request_hash", nullable = false, length = 64, columnDefinition = "VARCHAR(64)")
    private String requestHash;

    @Column(name = "channel", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String channel;

    @Column(name = "customer_id", nullable = true, columnDefinition = "BIGINT")
    private Long customerId;

    @Column(name = "created_by_user_id", nullable = false, columnDefinition = "BIGINT")
    private Long createdByUserId;

    @Column(name = "recipient_name", nullable = true, length = 150, columnDefinition = "NVARCHAR(150)")
    private String recipientName;

    @Column(name = "recipient_phone", nullable = true, length = 20, columnDefinition = "VARCHAR(20)")
    private String recipientPhone;

    @Column(name = "delivery_address", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String deliveryAddress;

    @Column(name = "order_status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String orderStatus;

    @Column(name = "payment_status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String paymentStatus;

    @Column(name = "fulfillment_status", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String fulfillmentStatus;

    @Column(name = "fulfillment_method", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String fulfillmentMethod;

    @Column(name = "payment_method", nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private String paymentMethod;

    @Column(name = "payment_due_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime paymentDueAt;

    @Column(name = "payment_reported_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime paymentReportedAt;

    @Column(name = "verification_due_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime verificationDueAt;

    @Column(name = "verification_extension_used", nullable = false, columnDefinition = "BIT")
    private Boolean verificationExtensionUsed = false;

    @Column(name = "payment_review_status", nullable = true, length = 30, columnDefinition = "VARCHAR(30)")
    private String paymentReviewStatus;

    @Column(name = "confirmed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime confirmedAt;

    @Column(name = "ready_for_pickup_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime readyForPickupAt;

    @Column(name = "pickup_due_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime pickupDueAt;

    @Column(name = "pickup_escalated_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime pickupEscalatedAt;

    @Column(name = "shipped_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime shippedAt;

    @Column(name = "carrier_name", nullable = true, length = 150, columnDefinition = "NVARCHAR(150)")
    private String carrierName;

    @Column(name = "tracking_code", nullable = true, length = 120, columnDefinition = "VARCHAR(120)")
    private String trackingCode;

    @Column(name = "delivery_failed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime deliveryFailedAt;

    @Column(name = "delivery_failure_reason", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String deliveryFailureReason;

    @Column(name = "shipment_returned_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime shipmentReturnedAt;

    @Column(name = "delivered_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime deliveredAt;

    @Column(name = "customer_received_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime customerReceivedAt;

    @Column(name = "completed_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime cancelledAt;

    @Column(name = "cancel_reason", nullable = true, length = 500, columnDefinition = "NVARCHAR(500)")
    private String cancelReason;

    @Column(name = "subtotal", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal subtotal;

    @Column(name = "sku_discount_total", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal skuDiscountTotal = BigDecimal.ZERO;

    @Column(name = "merchandise_amount", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal merchandiseAmount;

    @Column(name = "discount_id", nullable = true, columnDefinition = "BIGINT")
    private Long discountId;

    @Column(name = "discount_code_snapshot", nullable = true, length = 60, columnDefinition = "VARCHAR(60)")
    private String discountCodeSnapshot;

    @Column(name = "coupon_status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String couponStatus;

    @Column(name = "order_discount_total", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal orderDiscountTotal = BigDecimal.ZERO;

    @Column(name = "shipping_fee", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "grand_total", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal grandTotal;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "customer_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private Customer customerIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser createdByUserIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "discount_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private Discount discountIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public String getRequestKey() { return requestKey; }
    public void setRequestKey(String requestKey) { this.requestKey = requestKey; }

    public String getRequestHash() { return requestHash; }
    public void setRequestHash(String requestHash) { this.requestHash = requestHash; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }

    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getFulfillmentStatus() { return fulfillmentStatus; }
    public void setFulfillmentStatus(String fulfillmentStatus) { this.fulfillmentStatus = fulfillmentStatus; }

    public String getFulfillmentMethod() { return fulfillmentMethod; }
    public void setFulfillmentMethod(String fulfillmentMethod) { this.fulfillmentMethod = fulfillmentMethod; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public LocalDateTime getPaymentDueAt() { return paymentDueAt; }
    public void setPaymentDueAt(LocalDateTime paymentDueAt) { this.paymentDueAt = paymentDueAt; }

    public LocalDateTime getPaymentReportedAt() { return paymentReportedAt; }
    public void setPaymentReportedAt(LocalDateTime paymentReportedAt) { this.paymentReportedAt = paymentReportedAt; }

    public LocalDateTime getVerificationDueAt() { return verificationDueAt; }
    public void setVerificationDueAt(LocalDateTime verificationDueAt) { this.verificationDueAt = verificationDueAt; }

    public Boolean getVerificationExtensionUsed() { return verificationExtensionUsed; }
    public void setVerificationExtensionUsed(Boolean verificationExtensionUsed) { this.verificationExtensionUsed = verificationExtensionUsed; }

    public String getPaymentReviewStatus() { return paymentReviewStatus; }
    public void setPaymentReviewStatus(String paymentReviewStatus) { this.paymentReviewStatus = paymentReviewStatus; }

    public LocalDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(LocalDateTime confirmedAt) { this.confirmedAt = confirmedAt; }

    public LocalDateTime getReadyForPickupAt() { return readyForPickupAt; }
    public void setReadyForPickupAt(LocalDateTime readyForPickupAt) { this.readyForPickupAt = readyForPickupAt; }

    public LocalDateTime getPickupDueAt() { return pickupDueAt; }
    public void setPickupDueAt(LocalDateTime pickupDueAt) { this.pickupDueAt = pickupDueAt; }

    public LocalDateTime getPickupEscalatedAt() { return pickupEscalatedAt; }
    public void setPickupEscalatedAt(LocalDateTime pickupEscalatedAt) { this.pickupEscalatedAt = pickupEscalatedAt; }

    public LocalDateTime getShippedAt() { return shippedAt; }
    public void setShippedAt(LocalDateTime shippedAt) { this.shippedAt = shippedAt; }

    public String getCarrierName() { return carrierName; }
    public void setCarrierName(String carrierName) { this.carrierName = carrierName; }

    public String getTrackingCode() { return trackingCode; }
    public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }

    public LocalDateTime getDeliveryFailedAt() { return deliveryFailedAt; }
    public void setDeliveryFailedAt(LocalDateTime deliveryFailedAt) { this.deliveryFailedAt = deliveryFailedAt; }

    public String getDeliveryFailureReason() { return deliveryFailureReason; }
    public void setDeliveryFailureReason(String deliveryFailureReason) { this.deliveryFailureReason = deliveryFailureReason; }

    public LocalDateTime getShipmentReturnedAt() { return shipmentReturnedAt; }
    public void setShipmentReturnedAt(LocalDateTime shipmentReturnedAt) { this.shipmentReturnedAt = shipmentReturnedAt; }

    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }

    public LocalDateTime getCustomerReceivedAt() { return customerReceivedAt; }
    public void setCustomerReceivedAt(LocalDateTime customerReceivedAt) { this.customerReceivedAt = customerReceivedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getSkuDiscountTotal() { return skuDiscountTotal; }
    public void setSkuDiscountTotal(BigDecimal skuDiscountTotal) { this.skuDiscountTotal = skuDiscountTotal; }

    public BigDecimal getMerchandiseAmount() { return merchandiseAmount; }
    public void setMerchandiseAmount(BigDecimal merchandiseAmount) { this.merchandiseAmount = merchandiseAmount; }

    public Long getDiscountId() { return discountId; }
    public void setDiscountId(Long discountId) { this.discountId = discountId; }

    public String getDiscountCodeSnapshot() { return discountCodeSnapshot; }
    public void setDiscountCodeSnapshot(String discountCodeSnapshot) { this.discountCodeSnapshot = discountCodeSnapshot; }

    public String getCouponStatus() { return couponStatus; }
    public void setCouponStatus(String couponStatus) { this.couponStatus = couponStatus; }

    public BigDecimal getOrderDiscountTotal() { return orderDiscountTotal; }
    public void setOrderDiscountTotal(BigDecimal orderDiscountTotal) { this.orderDiscountTotal = orderDiscountTotal; }

    public BigDecimal getShippingFee() { return shippingFee; }
    public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }

    public BigDecimal getGrandTotal() { return grandTotal; }
    public void setGrandTotal(BigDecimal grandTotal) { this.grandTotal = grandTotal; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Customer getCustomerIdRef() { return customerIdRef; }
    public AppUser getCreatedByUserIdRef() { return createdByUserIdRef; }
    public Discount getDiscountIdRef() { return discountIdRef; }
}
