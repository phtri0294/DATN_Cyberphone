package cyberphone.com.discount.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutCouponSnapshot;

/**
 * CODE0064 Sprint3 B06: pure, read-only authoritative voucher evaluation.
 * Does NOT reserve/increment usage, commit, validate HTTP identity, or authorize a role.
 * Inputs MUST be a server-sourced snapshot. Checkout still rechecks under DB locks.
 * Preserves CODE0035 VND and HALF_UP-once quote semantics.
 */
public final class DiscountQuoteEvaluationPolicy {
    private DiscountQuoteEvaluationPolicy() {}
    private static final BigDecimal HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal MAX = new BigDecimal("99999999999999999.99");

    public static BigDecimal calculate(String requestedCode, CheckoutCouponSnapshot coupon,
                                       BigDecimal merchandise, LocalDateTime now) {
        Objects.requireNonNull(now, "trusted server time");
        if (requestedCode == null || requestedCode.isBlank() || coupon == null || coupon.id() <= 0
                || !requestedCode.equals(coupon.code()) || !"ACTIVE".equals(coupon.status())
                || coupon.version() < 0)
            throw blocked("coupon missing or inactive");
        if (coupon.starts() == null || coupon.ends() == null
                || !coupon.starts().isBefore(coupon.ends())
                || now.isBefore(coupon.starts()) || !now.isBefore(coupon.ends()))
            throw blocked("coupon expired/not yet valid");
        if (coupon.usageCount() < 0 || (coupon.usageLimit() != null
                && (coupon.usageLimit() <= 0 || coupon.usageCount() >= coupon.usageLimit())))
            throw blocked("coupon exhausted");
        BigDecimal eligibleAmount = money(merchandise, "merchandise");
        if (eligibleAmount.compareTo(money(coupon.minimum(), "coupon minimum")) < 0)
            throw blocked("coupon minimum not met");
        BigDecimal value = money(coupon.value(), "coupon value");
        if (value.signum() == 0) throw blocked("zero coupon");
        BigDecimal amount;
        if ("PERCENT".equals(coupon.type())) {
            if (value.compareTo(HUNDRED) > 0) throw blocked("percent > 100");
            amount = money(eligibleAmount.multiply(value)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP), "percentage amount");
        } else if ("AMOUNT".equals(coupon.type())) {
            amount = value;
        } else throw blocked("unknown coupon type");
        if (coupon.maximum() != null) amount = amount.min(money(coupon.maximum(), "coupon cap"));
        return amount.min(eligibleAmount);
    }

    private static BigDecimal money(BigDecimal amount, String label) {
        if (amount == null) throw blocked("missing " + label);
        try {
            BigDecimal value = amount.setScale(2, RoundingMode.UNNECESSARY);
            if (value.signum() < 0 || value.compareTo(MAX) > 0) throw blocked("out of range " + label);
            return value;
        } catch (ArithmeticException e) {
            throw blocked("sub-cent money " + label);
        }
    }
    private static IllegalStateException blocked(String reason) {
        return new IllegalStateException(reason);
    }
}
