package cyberphone.com.warehouse.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import cyberphone.com.warehouse.service.InventoryCatalogFreshnessReviewPolicy.ReadEvidence;
import cyberphone.com.warehouse.service.InventoryCatalogFreshnessReviewPolicy.ReadSource;
import cyberphone.com.warehouse.service.InventoryCatalogObservationSeriesPolicy.Observation;

/**
 * CODE0047 REVIEW-ONLY: cross-check DECLARED read provenance against an ordered
 * sequence of Catalog snapshots. Does not connect to SQL, JPA or Hibernate.
 * Neither consistent timestamps nor claimed locks establish write permission.
 */
public final class InventoryCatalogReadSequenceReviewPolicy {
    private InventoryCatalogReadSequenceReviewPolicy() { }

    public enum Concern {
        OBSERVED_METADATA_DRIFT, OBSERVED_ABA, TIMESTAMP_REGRESSION,
        METADATA_CHANGED_WITH_UNCHANGED_TIMESTAMPS,
        DECLARED_CACHED_READ, DECLARED_NO_TRANSACTION,
        DECLARED_NO_CATALOG_LOCK, DECLARED_NO_VERSION,
        DECLARED_NO_RUNTIME_PROVENANCE, INCONSISTENT_LOCK_CLAIM,
        NEW_TRANSACTION_SOURCE_WITH_SAME_CONTEXT,
        INCONSISTENT_TRANSACTION_CONTEXT,
        UNOBSERVED_CHANGES_POSSIBLE, RUNTIME_SQL_EVIDENCE_NOT_VERIFIED
    }

    /** transactionContext is an opaque caller-supplied label, not a verified tx ID. */
    public record Point(String transactionContext, Observation observation, ReadEvidence provenance) {
        public Point {
            if (transactionContext == null || transactionContext.isBlank()) {
                throw new IllegalArgumentException("transactionContext is required");
            }
            Objects.requireNonNull(observation, "observation");
            Objects.requireNonNull(provenance, "provenance");
        }
    }

    public record Report(List<Concern> concerns, boolean warehouseWriteAuthorized) {
        public Report {
            concerns = List.copyOf(Objects.requireNonNull(concerns, "concerns"));
            if (warehouseWriteAuthorized) {
                throw new IllegalArgumentException("review evidence cannot authorize Warehouse write");
            }
        }
        public boolean has(Concern concern) { return concerns.contains(Objects.requireNonNull(concern)); }
    }

    /**
     * Fail closed on inconsistent monotonic timestamps or incomplete metadata.
     * LocalDateTime of snapshot observation and Instant of read evidence are
     * deliberately NOT converted across timezones: caller must establish clock
     * correspondence separately with trusted runtime evidence.
     */
    public static Report review(List<Point> input) {
        Objects.requireNonNull(input, "points");
        if (input.size() < 2 || input.size() > 256) {
            throw new IllegalArgumentException("2..256 ordered read points required");
        }
        var points = List.copyOf(input);
        var observations = new ArrayList<Observation>();
        var concerns = EnumSet.noneOf(Concern.class);
        Instant last = null;
        Point previous = null;
        for (Point point : points) {
            observations.add(point.observation());
            ReadEvidence e = point.provenance();
            if (last != null && !e.observedAt().isAfter(last)) {
                throw new IllegalArgumentException("declared provenance time must increase strictly");
            }
            last = e.observedAt();
            if (!point.observation().evidence().hasRequiredReviewMetadata()) {
                throw new IllegalStateException("incomplete catalog snapshot");
            }
            if (e.source() == ReadSource.FIRST_LEVEL_CACHE || e.source() == ReadSource.SECOND_LEVEL_CACHE) {
                concerns.add(Concern.DECLARED_CACHED_READ);
            }
            if (!e.activeTransaction()) concerns.add(Concern.DECLARED_NO_TRANSACTION);
            if (!e.catalogRowsLocked()) concerns.add(Concern.DECLARED_NO_CATALOG_LOCK);
            if (!e.rowVersionVerified()) concerns.add(Concern.DECLARED_NO_VERSION);
            if (!e.runtimeProvenanceVerified()) concerns.add(Concern.DECLARED_NO_RUNTIME_PROVENANCE);
            if (e.catalogRowsLocked() && !e.activeTransaction()) {
                concerns.add(Concern.INCONSISTENT_LOCK_CLAIM);
            }
            if (previous != null) {
                if (!previous.transactionContext().equals(point.transactionContext())) {
                    concerns.add(Concern.INCONSISTENT_TRANSACTION_CONTEXT);
                } else if (e.source() == ReadSource.NEW_TRANSACTION_QUERY) {
                    concerns.add(Concern.NEW_TRANSACTION_SOURCE_WITH_SAME_CONTEXT);
                }
            }
            previous = point;
        }
        var series = InventoryCatalogObservationSeriesPolicy.review(observations);
        if (series.observedDrift()) concerns.add(Concern.OBSERVED_METADATA_DRIFT);
        if (series.observedAba()) concerns.add(Concern.OBSERVED_ABA);
        if (series.timestampRegressionObserved()) concerns.add(Concern.TIMESTAMP_REGRESSION);
        if (series.metadataChangedWithUnchangedTimestamps()) {
            concerns.add(Concern.METADATA_CHANGED_WITH_UNCHANGED_TIMESTAMPS);
        }
        // These two risks remain even for a perfect, caller-declared input.
        concerns.add(Concern.UNOBSERVED_CHANGES_POSSIBLE);
        concerns.add(Concern.RUNTIME_SQL_EVIDENCE_NOT_VERIFIED);
        return new Report(new ArrayList<>(concerns), false);
    }
}
