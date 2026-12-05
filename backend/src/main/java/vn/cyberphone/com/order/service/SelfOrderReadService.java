package cyberphone.com.order.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface SelfOrderReadService {
    record Summary(String id, String code, LocalDateTime createdAt, String status,
            String paymentStatus, String fulfillmentStatus, BigDecimal grandTotal) {}

    record OrderPage(List<Summary> content, int page, int size, long totalElements) {}

    record Line(String id, String productName, String sku, String variant,
            int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}

    record Detail(Summary order, String paymentMethod, String recipientName, String recipientPhone,
            String deliveryAddress, BigDecimal subtotal, BigDecimal skuDiscount, BigDecimal couponDiscount,
            BigDecimal shippingFee, List<Line> items, boolean canRequestCancellation,
            String cancelReason, LocalDateTime cancelledAt, String paymentReviewStatus,
            LocalDateTime paymentReportedAt, boolean canReportBankTransfer, boolean canReview) {}

    OrderPage list(long owner, int page, int size);

    Detail detail(long owner, long id);
}
