package cyberphone.com.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Server-side Discount snapshot acquired under a lock; NOT an applied/held voucher. */
public record CheckoutCouponSnapshot(long id, String code, String status, String type,
        BigDecimal value, BigDecimal maximum, BigDecimal minimum,
        Integer usageLimit, int usageCount, int version,
        LocalDateTime starts, LocalDateTime ends) {}
