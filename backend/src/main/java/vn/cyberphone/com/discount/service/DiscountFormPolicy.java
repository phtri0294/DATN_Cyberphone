package cyberphone.com.discount.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Strict server-side validation shared by the Discount writer and offline checks. */
public final class DiscountFormPolicy {
    private DiscountFormPolicy() {}
    public record Input(String code, String name, String discountType,
            BigDecimal discountValue, BigDecimal maxDiscount,
            BigDecimal minMerchandiseAmount, Integer usageLimit,
            LocalDateTime startAt, LocalDateTime endAt, String status) {}
    private static final BigDecimal MAX = new BigDecimal("99999999999999999.99");
    public static Input validate(Input value) {
        if (value == null || value.code() == null || !value.code().matches("[A-Z0-9_-]{1,60}"))
            throw new IllegalArgumentException("invalid discount code");
        if (value.name() == null || value.name().isBlank() || value.name().length() > 150
                || value.name().chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("invalid discount name");
        if (!"PERCENT".equals(value.discountType()) && !"AMOUNT".equals(value.discountType()))
            throw new IllegalArgumentException("invalid discount type");
        BigDecimal amount = money(value.discountValue(), false);
        if ("PERCENT".equals(value.discountType()) && amount.compareTo(new BigDecimal("100.00")) > 0)
            throw new IllegalArgumentException("percent over 100");
        if (value.maxDiscount() != null) money(value.maxDiscount(), true);
        money(value.minMerchandiseAmount(), true);
        if (value.usageLimit() != null && value.usageLimit() < 1)
            throw new IllegalArgumentException("invalid usage limit");
        if (value.startAt() == null || value.endAt() == null || !value.startAt().isBefore(value.endAt()))
            throw new IllegalArgumentException("invalid discount duration");
        if (!"ACTIVE".equals(value.status()) && !"INACTIVE".equals(value.status()))
            throw new IllegalArgumentException("invalid status");
        return value;
    }
    public static BigDecimal validateMerchandise(BigDecimal amount) { return money(amount,true); }
    private static BigDecimal money(BigDecimal amount, boolean allowZero) {
        if (amount == null || amount.scale() > 2 || amount.signum() < 0 ||
                (!allowZero && amount.signum() == 0) || amount.compareTo(MAX) > 0)
            throw new IllegalArgumentException("invalid money amount");
        return amount;
    }
}
