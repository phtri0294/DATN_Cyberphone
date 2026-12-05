package cyberphone.com.warehouse.service;

import java.util.Objects;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import cyberphone.com.warehouse.dto.InventoryLockedContext;

/** CODE0041 internal preflight, no registration, no persistence, no HTTP.
 * Intentionally does NOT grant approval to call a CONSUME/RELEASE writer. G3 is unsigned.
 * Existing movement evidence is read only after locks are held, in the SAME caller TX.
 */
public final class InventoryTransitionReviewCoordinator {
    private final InventoryTransitionLockSource locks;
    private final InventoryTransitionEvidenceSource movements;
    public InventoryTransitionReviewCoordinator(InventoryTransitionLockSource locks,
            InventoryTransitionEvidenceSource movements) {
        this.locks = Objects.requireNonNull(locks);
        this.movements = Objects.requireNonNull(movements);
    }
    public record Review(InventoryLockedContext locked,
            InventoryTransitionIdempotencyPolicy.Decision evidenceDecision,
            boolean approvedForWrite) { }

    public Review inspectWithinCallerTransaction(long orderItemId,
            InventoryReservationTransitionPolicy.Operation operation) {
        Objects.requireNonNull(operation, "operation");
        if (orderItemId <= 0) throw new IllegalArgumentException("invalid OrderItem id");
        if (!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("warehouse review requires active caller transaction");
        InventoryLockedContext context = Objects.requireNonNull(
                locks.lockForInternalReview(orderItemId), "locked rows");
        if (context.reservation().orderItemId() != orderItemId)
            throw new IllegalStateException("locked wrong OrderItem");
        var evidence = Objects.requireNonNull(
                movements.readWithinLockedTransaction(orderItemId, operation), "evidence lookup");
        var outcome = InventoryTransitionReplayEvidencePolicy.decide(
                context.reservation(), operation, evidence.orElse(null));
        // Always false until G3 + Security + payment + schema + SQL concurrency are reviewed.
        return new Review(context, outcome, false);
    }
}
