package cyberphone.com.warehouse.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cyberphone.com.warehouse.dto.InventoryCatalogEvidence;

/**
 * CODE0044 DIAGNOSTIC ONLY: compares two *unlocked* catalog observations.
 * This can flag known metadata drift; matching snapshots DO NOT prove stability
 * (ABA changes, timestamp collisions, concurrent transactions and cache effects).
 * This policy never grants G3, mutation, transactional or HTTP authorization.
 */
public final class InventoryCatalogDriftReviewPolicy {
    private InventoryCatalogDriftReviewPolicy() { }

    public enum Field {
        PRODUCT_ID, PRODUCT_TYPE, VARIANT_STATUS, PRODUCT_STATUS,
        SKU_CODE, LIST_PRICE, SALE_PRICE, VARIANT_UPDATED_AT, PRODUCT_UPDATED_AT
    }

    public record Assessment(List<Field> changedFields, boolean authorizedForWarehouseWrite) {
        public Assessment {
            changedFields = List.copyOf(Objects.requireNonNull(changedFields, "changed fields"));
            if (authorizedForWarehouseWrite)
                throw new IllegalArgumentException("catalog snapshot review cannot authorize Warehouse writes");
        }
        public boolean driftObserved() { return !changedFields.isEmpty(); }
    }

    public static Assessment compare(InventoryCatalogEvidence before, InventoryCatalogEvidence after) {
        Objects.requireNonNull(before, "before catalog snapshot");
        Objects.requireNonNull(after, "after catalog snapshot");
        if (before.variantId() != after.variantId())
            throw new IllegalArgumentException("snapshots must refer to the same ProductVariant");
        if (!before.hasRequiredReviewMetadata() || !after.hasRequiredReviewMetadata())
            throw new IllegalStateException("incomplete catalog evidence cannot be compared");

        List<Field> changed = new ArrayList<>();
        if (before.productId() != after.productId()) changed.add(Field.PRODUCT_ID);
        if (!Objects.equals(before.productType(), after.productType())) changed.add(Field.PRODUCT_TYPE);
        if (!Objects.equals(before.variantStatus(), after.variantStatus())) changed.add(Field.VARIANT_STATUS);
        if (!Objects.equals(before.productStatus(), after.productStatus())) changed.add(Field.PRODUCT_STATUS);
        if (!Objects.equals(before.skuCode(), after.skuCode())) changed.add(Field.SKU_CODE);
        // Exact BigDecimal equality intentionally flags scale differences conservatively.
        if (!Objects.equals(before.listPrice(), after.listPrice())) changed.add(Field.LIST_PRICE);
        if (!Objects.equals(before.salePrice(), after.salePrice())) changed.add(Field.SALE_PRICE);
        if (!Objects.equals(before.variantUpdatedAt(), after.variantUpdatedAt())) changed.add(Field.VARIANT_UPDATED_AT);
        if (!Objects.equals(before.productUpdatedAt(), after.productUpdatedAt())) changed.add(Field.PRODUCT_UPDATED_AT);
        return new Assessment(changed, false);
    }
}
