package cyberphone.com.warehouse.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import cyberphone.com.warehouse.dto.InventoryCatalogEvidence;
import cyberphone.com.warehouse.service.InventoryCatalogFreshnessReviewPolicy.ReadEvidence;
import cyberphone.com.warehouse.service.InventoryCatalogFreshnessReviewPolicy.ReadSource;

/**
 * CODE0048 REVIEW-ONLY: examine a bounded, caller-declared cohort of independent
 * ProductVariant/Product reads. Detect inconsistencies that per-variant series
 * checks cannot detect (cross-variant product disagreement and duplicate SKU).
 *
 * The source currently reads metadata WITHOUT a Product/Variant lock and lacks
 * entity @Version. A consistent cohort is NOT an atomic SQL Server snapshot:
 * all evidence, transaction identities and time order are caller-declared.
 * Never authorizes any Warehouse write, G3 or HTTP route.
 */
public final class InventoryCatalogCohortConsistencyPolicy {
    private InventoryCatalogCohortConsistencyPolicy() { }

    public enum Concern {
        SAME_PRODUCT_METADATA_DISAGREEMENT,
        SKU_SHARED_BY_DISTINCT_VARIANTS,
        REPEATED_VARIANT_METADATA_DISAGREEMENT,
        MIXED_TRANSACTION_CONTEXT,
        DECLARED_CACHED_READ,
        MISSING_ACTIVE_TRANSACTION,
        MISSING_CATALOG_LOCK,
        MISSING_VERIFIED_ROW_VERSION,
        MISSING_RUNTIME_PROVENANCE,
        UNVERIFIED_SQL_COLLATION,
        UNOBSERVED_CONCURRENT_CHANGES_POSSIBLE,
        NOT_ATOMIC_SQL_SNAPSHOT
    }

    /** transactionContext identifies only the caller's asserted read context. */
    public record Sample(String transactionContext, InventoryCatalogEvidence evidence,
            ReadEvidence readEvidence) {
        public Sample {
            if (transactionContext == null || transactionContext.isBlank())
                throw new IllegalArgumentException("transactionContext required");
            Objects.requireNonNull(evidence, "catalog evidence");
            Objects.requireNonNull(readEvidence, "read evidence");
        }
    }

    /** Immutable, conservative result; caller cannot forge authorization=true. */
    public record Report(List<Concern> concerns, int sampleCount, int distinctVariantCount,
            boolean warehouseWriteAuthorized) {
        public Report {
            concerns = List.copyOf(Objects.requireNonNull(concerns, "concerns"));
            if (sampleCount < 2 || distinctVariantCount < 1 || distinctVariantCount > sampleCount)
                throw new IllegalArgumentException("invalid cohort counts");
            if (warehouseWriteAuthorized)
                throw new IllegalArgumentException("cohort review cannot authorize Warehouse writes");
        }
        public boolean has(Concern concern) { return concerns.contains(Objects.requireNonNull(concern)); }
    }

    public static Report review(List<Sample> input) {
        Objects.requireNonNull(input, "samples");
        if (input.size() < 2 || input.size() > 512)
            throw new IllegalArgumentException("cohort must contain 2..512 ordered samples");
        List<Sample> samples = List.copyOf(input); // fail closed on null entries
        EnumSet<Concern> concerns = EnumSet.noneOf(Concern.class);
        Map<Long, InventoryCatalogEvidence> firstByVariant = new HashMap<>();
        Map<Long, InventoryCatalogEvidence> firstByProduct = new HashMap<>();
        Map<String, Long> variantBySku = new HashMap<>();
        String firstContext = samples.get(0).transactionContext();
        Instant previousTime = null;

        for (Sample sample : samples) {
            InventoryCatalogEvidence e = sample.evidence();
            ReadEvidence provenance = sample.readEvidence();
            if (!e.hasRequiredReviewMetadata())
                throw new IllegalStateException("incomplete Product/ProductVariant metadata");
            if (previousTime != null && !provenance.observedAt().isAfter(previousTime))
                throw new IllegalArgumentException("cohort read times must strictly increase");
            previousTime = provenance.observedAt();
            if (!firstContext.equals(sample.transactionContext()))
                concerns.add(Concern.MIXED_TRANSACTION_CONTEXT);
            if (provenance.source() == ReadSource.FIRST_LEVEL_CACHE
                    || provenance.source() == ReadSource.SECOND_LEVEL_CACHE)
                concerns.add(Concern.DECLARED_CACHED_READ);
            if (!provenance.activeTransaction())
                concerns.add(Concern.MISSING_ACTIVE_TRANSACTION);
            if (!provenance.catalogRowsLocked())
                concerns.add(Concern.MISSING_CATALOG_LOCK);
            if (!provenance.rowVersionVerified())
                concerns.add(Concern.MISSING_VERIFIED_ROW_VERSION);
            if (!provenance.runtimeProvenanceVerified())
                concerns.add(Concern.MISSING_RUNTIME_PROVENANCE);

            InventoryCatalogEvidence oldVariant = firstByVariant.putIfAbsent(e.variantId(), e);
            if (oldVariant != null &&
                    InventoryCatalogDriftReviewPolicy.compare(oldVariant, e).driftObserved())
                concerns.add(Concern.REPEATED_VARIANT_METADATA_DISAGREEMENT);
            InventoryCatalogEvidence oldProduct = firstByProduct.putIfAbsent(e.productId(), e);
            if (oldProduct != null &&
                    (!Objects.equals(oldProduct.productType(), e.productType())
                    || !Objects.equals(oldProduct.productStatus(), e.productStatus())
                    || !Objects.equals(oldProduct.productUpdatedAt(), e.productUpdatedAt())))
                concerns.add(Concern.SAME_PRODUCT_METADATA_DISAGREEMENT);
            Long priorSkuVariant = variantBySku.putIfAbsent(e.skuCode(), e.variantId());
            if (priorSkuVariant != null && priorSkuVariant.longValue() != e.variantId())
                concerns.add(Concern.SKU_SHARED_BY_DISTINCT_VARIANTS);
        }
        // The SQL Server UNIQUE sku_code index may be case/accent-insensitive.
        // Exact Java string equality cannot establish database collation semantics.
        concerns.add(Concern.UNVERIFIED_SQL_COLLATION);
        concerns.add(Concern.UNOBSERVED_CONCURRENT_CHANGES_POSSIBLE);
        concerns.add(Concern.NOT_ATOMIC_SQL_SNAPSHOT);
        return new Report(new ArrayList<>(concerns), samples.size(), firstByVariant.size(), false);
    }
}
