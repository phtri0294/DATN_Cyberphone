package cyberphone.com.warehouse.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import cyberphone.com.warehouse.dto.InventoryCatalogEvidence;
import cyberphone.com.warehouse.service.InventoryCatalogDriftReviewPolicy.Field;

/**
 * CODE0045 REVIEW-ONLY. An immutable ordered series of UNLOCKED observations can
 * reveal an ABA reversal IF an intermediate value was actually observed. It
 * cannot prove the absence of unobserved changes, L1-cache staleness, concurrent
 * writes, repeatable-read snapshots or timestamp collisions.
 *
 * No method in this policy authorizes Inventory/IMEI writes or G3 approval.
 */
public final class InventoryCatalogObservationSeriesPolicy {
    private InventoryCatalogObservationSeriesPolicy() { }
    private static final int MAX_OBSERVATIONS = 256;

    /** observedAt is the caller's observation timestamp, NOT a DB row-version. */
    public record Observation(LocalDateTime observedAt, InventoryCatalogEvidence evidence) {
        public Observation {
            Objects.requireNonNull(observedAt, "observation timestamp");
            Objects.requireNonNull(evidence, "catalog evidence");
        }
    }

    public record Assessment(
            List<Field> fieldsChangedAtAnyPoint,
            List<Field> fieldsRevertedToBaseline,
            boolean timestampRegressionObserved,
            boolean metadataChangedWithUnchangedTimestamps,
            boolean authorizedForWarehouseWrite) {
        public Assessment {
            fieldsChangedAtAnyPoint = List.copyOf(Objects.requireNonNull(
                    fieldsChangedAtAnyPoint, "changed fields"));
            fieldsRevertedToBaseline = List.copyOf(Objects.requireNonNull(
                    fieldsRevertedToBaseline, "reverted fields"));
            if (authorizedForWarehouseWrite) {
                throw new IllegalArgumentException("observation-only review never authorizes writes");
            }
        }
        public boolean observedDrift() { return !fieldsChangedAtAnyPoint.isEmpty(); }
        public boolean observedAba() { return !fieldsRevertedToBaseline.isEmpty(); }
    }

    public static Assessment review(List<Observation> observations) {
        Objects.requireNonNull(observations, "observations");
        if (observations.size() < 2 || observations.size() > MAX_OBSERVATIONS) {
            throw new IllegalArgumentException("provide 2..256 observations");
        }
        List<Observation> series = List.copyOf(observations); // also rejects null elements
        Observation first = series.get(0);
        InventoryCatalogEvidence baseline = first.evidence();
        if (!baseline.hasRequiredReviewMetadata()) {
            throw new IllegalStateException("incomplete baseline metadata");
        }
        EnumSet<Field> observed = EnumSet.noneOf(Field.class);
        boolean regression = false;
        boolean timestampCollision = false;
        for (int i = 1; i < series.size(); i++) {
            Observation previous = series.get(i - 1);
            Observation current = series.get(i);
            if (!current.observedAt().isAfter(previous.observedAt())) {
                throw new IllegalArgumentException("observation times must increase strictly");
            }
            var diff = InventoryCatalogDriftReviewPolicy.compare(previous.evidence(), current.evidence());
            observed.addAll(diff.changedFields());
            InventoryCatalogEvidence old = previous.evidence();
            InventoryCatalogEvidence next = current.evidence();
            if (next.variantUpdatedAt().isBefore(old.variantUpdatedAt())
                    || next.productUpdatedAt().isBefore(old.productUpdatedAt())) {
                regression = true;
            }
            boolean nonTimeMetadataChanged = diff.changedFields().stream().anyMatch(
                    f -> f != Field.VARIANT_UPDATED_AT && f != Field.PRODUCT_UPDATED_AT);
            if (nonTimeMetadataChanged
                    && old.variantUpdatedAt().equals(next.variantUpdatedAt())
                    && old.productUpdatedAt().equals(next.productUpdatedAt())) {
                timestampCollision = true;
            }
        }
        InventoryCatalogEvidence last = series.get(series.size() - 1).evidence();
        EnumSet<Field> finalDiff = EnumSet.noneOf(Field.class);
        finalDiff.addAll(InventoryCatalogDriftReviewPolicy.compare(baseline, last).changedFields());
        // An observed field returned to baseline at the END, possibly after intermediate changes.
        EnumSet<Field> reverted = EnumSet.copyOf(observed);
        reverted.removeAll(finalDiff);
        return new Assessment(new ArrayList<>(observed), new ArrayList<>(reverted),
                regression, timestampCollision, false);
    }
}
