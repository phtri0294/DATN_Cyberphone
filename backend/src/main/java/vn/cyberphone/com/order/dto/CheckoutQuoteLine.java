package cyberphone.com.order.dto;

import java.math.BigDecimal;

/** Immutable OrderItem pricing candidate: database values only, no stock mutation. */
public record CheckoutQuoteLine(long variantId, int quantity,
        String productName, String skuCode, String variantName, String productType,
        BigDecimal unitListPrice, BigDecimal unitSellingPrice,
        BigDecimal listTotal, BigDecimal skuDiscountTotal, BigDecimal lineTotal) {}
