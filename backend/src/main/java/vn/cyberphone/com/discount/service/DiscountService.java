package cyberphone.com.discount.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;

public interface DiscountService {
    record DiscountData(Long id, String code, String name, String type, BigDecimal value,
            BigDecimal maximum, BigDecimal minimum, Integer usageLimit, Integer usageCount,
            LocalDateTime startAt, LocalDateTime endAt, String status) {}

    record CouponCheck(String code, BigDecimal merchandiseAmount, BigDecimal reduction, BigDecimal payable) {}

    Page<DiscountData> list(int page, int size);

    DiscountData create(DiscountFormPolicy.Input input);

    DiscountData update(long id, DiscountFormPolicy.Input input);

    CouponCheck validate(String code, BigDecimal amount);
}
