package cyberphone.com.warehouse.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CODE0042 snapshot of ProductVariant/Product metadata observed without row locks.
 * Diagnostic/review evidence ONLY. Never suitable to authorize warehouse mutation.
 * No version columns exist on these entities in the current V3.6 mapping.
 */
public record InventoryCatalogEvidence(
        long variantId, long productId, String productType,
        String variantStatus, String productStatus, String skuCode,
        BigDecimal listPrice, BigDecimal salePrice,
        LocalDateTime variantUpdatedAt, LocalDateTime productUpdatedAt) {
    public InventoryCatalogEvidence {
        if (variantId <= 0 || productId <= 0 || productType == null || productType.isBlank())
            throw new IllegalStateException("missing catalog identity or type");
    }

    /** Completeness check only, NOT an ACTIVE status or price/business-rule decision. */
    public boolean hasRequiredReviewMetadata() {
        return variantStatus != null && !variantStatus.isBlank()
                && productStatus != null && !productStatus.isBlank()
                && skuCode != null && !skuCode.isBlank()
                && listPrice != null && listPrice.signum() >= 0
                && (salePrice == null || salePrice.signum() >= 0)
                && variantUpdatedAt != null && productUpdatedAt != null;
    }

    /** G3 not approved; source used LockModeType.NONE, without @Version. Always false. */
    public boolean authorizedForWarehouseWrite() { return false; }
}
