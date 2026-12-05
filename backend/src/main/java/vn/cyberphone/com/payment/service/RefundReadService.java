package cyberphone.com.payment.service;

import java.time.LocalDateTime;
import java.util.List;

public interface RefundReadService {
    record RefundItem(String refundId, String refundCode, String orderId,
            String paymentTransactionId, String reason, String status,
            String requestedAmount, String approvedAmount, String executedAmount,
            LocalDateTime createdAt, LocalDateTime dueAt) {}

    record RefundPage(List<RefundItem> items, int page, int size,
            long totalElements, int totalPages) {}

    RefundPage list(int page, int size);

    RefundItem one(long id);
}
