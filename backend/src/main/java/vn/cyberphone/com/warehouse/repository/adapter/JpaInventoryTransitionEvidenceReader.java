package cyberphone.com.warehouse.repository.adapter;

import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import cyberphone.com.warehouse.entity.InventoryMovement;
import cyberphone.com.warehouse.repository.InventoryMovementRepository;
import cyberphone.com.warehouse.service.InventoryReservationTransitionPolicy;
import cyberphone.com.warehouse.service.InventoryTransitionIdempotencyPolicy;
import cyberphone.com.warehouse.service.InventoryTransitionEvidenceSource;
import cyberphone.com.warehouse.service.InventoryTransitionReplayEvidencePolicy;

/**
 * CODE0040 JPA read-only candidate, NOT a warehouse writer or a concurrency guarantee.
 * Must be invoked from a future writer AFTER acquiring OrderItem and inventory locks
 * inside the SAME transaction. No transaction starts here and no HTTP endpoint is exposed.
 */
public final class JpaInventoryTransitionEvidenceReader implements InventoryTransitionEvidenceSource {
    private final InventoryMovementRepository movements;

    public JpaInventoryTransitionEvidenceReader(InventoryMovementRepository movements) {
        this.movements = Objects.requireNonNull(movements, "movements");
    }

    @Override public Optional<InventoryTransitionReplayEvidencePolicy.MovementEvidence> readWithinLockedTransaction(
            long orderItemId, InventoryReservationTransitionPolicy.Operation operation) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("inventory evidence must be read inside an active transaction");
        }
        String eventKey = InventoryTransitionIdempotencyPolicy.eventKey(orderItemId, operation);
        return movements.findByEventKey(eventKey).map(movement -> {
            var evidence = map(movement);
            if (!eventKey.equals(evidence.eventKey())) {
                throw new IllegalStateException("inventory event key lookup returned mismatched movement");
            }
            return evidence;
        });
    }

    private InventoryTransitionReplayEvidencePolicy.MovementEvidence map(InventoryMovement movement) {
        if (movement.getEventKey() == null || movement.getMovementType() == null
                || movement.getOrderItemId() == null || movement.getVariantId() == null
                || movement.getOnHandDelta() == null || movement.getReservedDelta() == null) {
            throw new IllegalStateException("incomplete inventory movement evidence");
        }
        return new InventoryTransitionReplayEvidencePolicy.MovementEvidence(
                movement.getEventKey(), movement.getMovementType(),
                movement.getOrderItemId(), movement.getVariantId(), movement.getDeviceUnitId(),
                movement.getOnHandDelta(), movement.getReservedDelta());
    }
}
