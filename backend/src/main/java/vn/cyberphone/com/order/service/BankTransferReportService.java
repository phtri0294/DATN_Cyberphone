package cyberphone.com.order.service;

import cyberphone.com.order.entity.SalesOrder;
import java.time.LocalDateTime;

public interface BankTransferReportService {
    record ReportedOrder(String orderId, String orderCode, String paymentStatus,
            String paymentReviewStatus, LocalDateTime paymentReportedAt,
            LocalDateTime verificationDueAt) {}

    record QueueItem(String orderId, String orderCode, LocalDateTime reportedAt,
            LocalDateTime verificationDueAt, String amountDue) {}

    record QueuePage(java.util.List<QueueItem> items, int page, int size,
            long totalElements, int totalPages) {}

    boolean canReport(SalesOrder order);

    ReportedOrder report(long actorUserId, long orderId);

    QueuePage reconciliationQueue(int page, int size);
}
