package cyberphone.com.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Snapshot populated from ProductVariant + Product (never from a client request).
 * The database rows must remain locked by a FUTURE atomic checkout writer transaction.
 */
public record CheckoutPricedSku(long variantId, String skuCode, String variantName,
        String productName, String productType, String productStatus, String variantStatus,
        BigDecimal listPrice, BigDecimal salePrice,
        LocalDateTime saleStartAt, LocalDateTime saleEndAt) {}
