package cyberphone.com.payment.service;

import java.time.LocalDateTime;
import java.util.List;

public interface PaymentReadService {
    record PaymentRow(String id, String transactionCode, String paymentMethod,
            String paymentSource, String status, String reconciliationStatus,
            String amount, String appliedAmount, LocalDateTime bankReceivedAt,
            LocalDateTime confirmedAt) {}

    record PaymentPage(String orderId, List<PaymentRow> items, int page,
            int size, long totalElements, int totalPages) {}

    PaymentPage forOrder(long orderId, int page, int size);

    PaymentRow one(long paymentId);
}
