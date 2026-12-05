package cyberphone.com.warehouse.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * CODE0046 REVIEW-ONLY: evaluates DECLARED read provenance, not an actual SQL read.
 * Even a new transaction, refresh, lock or row version is not a G3 approval.
 * The caller must independently verify these facts from runtime evidence.
 */
public final class InventoryCatalogFreshnessReviewPolicy {
    private InventoryCatalogFreshnessReviewPolicy() { }

    public enum ReadSource {
        FIRST_LEVEL_CACHE, SECOND_LEVEL_CACHE, SAME_TRANSACTION_QUERY,
        EXPLICIT_REFRESH, NEW_TRANSACTION_QUERY, UNKNOWN
    }

    public enum Concern {
        UNKNOWN_SOURCE, CACHED_ENTITY, NO_ACTIVE_TRANSACTION,
        NO_CATALOG_ROW_LOCK, NO_VERIFIED_ROW_VERSION,
        NO_RUNTIME_PROVENANCE, UNOBSERVED_ABA_REMAINS_POSSIBLE
    }

    public record ReadEvidence(ReadSource source, Instant observedAt,
            boolean activeTransaction, boolean catalogRowsLocked,
            boolean rowVersionVerified, boolean runtimeProvenanceVerified) {
        public ReadEvidence {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(observedAt, "observedAt");
        }
    }

    public record Assessment(List<Concern> concerns, boolean warehouseWriteAuthorized) {
        public Assessment {
            concerns = List.copyOf(Objects.requireNonNull(concerns, "concerns"));
            if (warehouseWriteAuthorized) {
                throw new IllegalArgumentException("read review cannot authorize inventory writes");
            }
        }
    }

    /** No write path and no entity manager interaction; always denies authorization. */
    public static Assessment review(ReadEvidence evidence) {
        Objects.requireNonNull(evidence, "evidence");
        var concerns = new ArrayList<Concern>();
        if (evidence.source() == ReadSource.UNKNOWN) concerns.add(Concern.UNKNOWN_SOURCE);
        if (evidence.source() == ReadSource.FIRST_LEVEL_CACHE
                || evidence.source() == ReadSource.SECOND_LEVEL_CACHE) concerns.add(Concern.CACHED_ENTITY);
        if (!evidence.activeTransaction()) concerns.add(Concern.NO_ACTIVE_TRANSACTION);
        if (!evidence.catalogRowsLocked()) concerns.add(Concern.NO_CATALOG_ROW_LOCK);
        if (!evidence.rowVersionVerified()) concerns.add(Concern.NO_VERIFIED_ROW_VERSION);
        if (!evidence.runtimeProvenanceVerified()) concerns.add(Concern.NO_RUNTIME_PROVENANCE);
        concerns.add(Concern.UNOBSERVED_ABA_REMAINS_POSSIBLE);
        return new Assessment(concerns, false);
    }
}
