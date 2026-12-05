package cyberphone.com.warehouse.service;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.warehouse.dto.InventoryCatalogEvidence;

/**
 * CODE0042 source-only review guard: binds ProductVariant to Product and records
 * unprotected metadata for review. DOES NOT validate a payment or authorize a writer.
 * No Spring wiring, persistence, catalog status transition, or additional row lock.
 */
public final class InventoryCatalogEvidencePolicy {
    private InventoryCatalogEvidencePolicy() { }

    public static InventoryCatalogEvidence inspectUnprotectedMetadata(
            long expectedVariantId, ProductVariant variant, Product product) {
        if (expectedVariantId <= 0 || variant == null || product == null
                || variant.getId() == null || variant.getId().longValue() != expectedVariantId
                || variant.getProductId() == null || variant.getProductId() <= 0
                || product.getId() == null || !variant.getProductId().equals(product.getId()))
            throw new IllegalStateException("catalog identity mismatch");
        return new InventoryCatalogEvidence(expectedVariantId, product.getId(), product.getProductType(),
                variant.getStatus(), product.getStatus(), variant.getSkuCode(),
                variant.getPrice(), variant.getSalePrice(),
                variant.getUpdatedAt(), product.getUpdatedAt());
    }
}
