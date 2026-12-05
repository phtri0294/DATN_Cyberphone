package cyberphone.com.payment.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Closed read projection; controlled evidence and transfer-reference columns are excluded. */
public interface RefundReadProjection {
    Long getId();
    String getRefundCode();
    Long getOrderId();
    Long getPaymentTransactionId();
    String getRefundReason();
    String getStatus();
    BigDecimal getRequestedAmount();
    BigDecimal getApprovedAmount();
    BigDecimal getExecutedAmount();
    LocalDateTime getCreatedAt();
    LocalDateTime getDueAt();
}
