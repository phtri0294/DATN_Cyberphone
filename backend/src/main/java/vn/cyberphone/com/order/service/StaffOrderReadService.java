package cyberphone.com.order.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;

public interface StaffOrderReadService {
    record OrderData(Long id, String code, String channel, String status,
            String paymentStatus, String fulfillmentStatus, String paymentMethod,
            String recipientName, String recipientPhone, String deliveryAddress,
            BigDecimal grandTotal, LocalDateTime createdAt) {}

    Page<OrderData> list(int page, int size);

    OrderData one(long id);
}
