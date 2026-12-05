package cyberphone.com.order.dto;

import java.math.BigDecimal;
import java.util.List;

/** No authority to place an order: valid only inside the transaction that locks source rows. */
public record CheckoutQuote(List<CheckoutQuoteLine> lines, BigDecimal subtotal,
        BigDecimal skuDiscountTotal, BigDecimal merchandiseAmount,
        Long discountId, String discountCode, BigDecimal orderDiscountTotal,
        BigDecimal shippingFee, BigDecimal grandTotal) {
    public CheckoutQuote { lines = List.copyOf(lines); }
}
