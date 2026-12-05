package cyberphone.com.warehouse.service;

import java.util.Objects;

/**
 * CODE0040: conservative server-side replay evidence check for a future warehouse writer.
 * Movement metadata is read from the database, NEVER from an HTTP request. Does not mutate.
 * A matching event key alone is insufficient: the movement type, linked IMEI and deltas
 * must agree with the terminal OrderItem state. Database concurrency is NOT proven here.
 *
 * NOTE: CONSUME / RELEASE are candidate movement type labels pending the warehouse G3 contract.
 */
public final class InventoryTransitionReplayEvidencePolicy {
    public record MovementEvidence(String eventKey, String movementType,
            long orderItemId, long variantId, Long deviceUnitId,
            int onHandDelta, int reservedDelta) { }

    private InventoryTransitionReplayEvidencePolicy() { }

    public static InventoryTransitionIdempotencyPolicy.Decision decide(
            InventoryReservationTransitionPolicy.Snapshot locked,
            InventoryReservationTransitionPolicy.Operation operation,
            MovementEvidence evidence) {
        Objects.requireNonNull(locked, "locked server snapshot");
        Objects.requireNonNull(operation, "operation");
        if (evidence == null) {
            return InventoryTransitionIdempotencyPolicy.decide(locked, operation, null);
        }
        if (locked.quantity() <= 0 || locked.quantity() > 20) {
            return InventoryTransitionIdempotencyPolicy.Decision.CONFLICT;
        }
        String expectedKey = InventoryTransitionIdempotencyPolicy.eventKey(locked.orderItemId(), operation);
        if (!expectedKey.equals(evidence.eventKey())
                || !operation.name().equals(evidence.movementType())
                || evidence.orderItemId() != locked.orderItemId()
                || evidence.variantId() != locked.variantId()
                || evidence.onHandDelta() != (operation == InventoryReservationTransitionPolicy.Operation.CONSUME
                        ? -locked.quantity() : 0)
                || evidence.reservedDelta() != -locked.quantity()) {
            return InventoryTransitionIdempotencyPolicy.Decision.CONFLICT;
        }
        if ("IPHONE".equals(locked.productType())
                && operation == InventoryReservationTransitionPolicy.Operation.CONSUME) {
            if (locked.deviceUnitId() == null || locked.deviceUnitId() <= 0
                    || !locked.deviceUnitId().equals(evidence.deviceUnitId())) {
                return InventoryTransitionIdempotencyPolicy.Decision.CONFLICT;
            }
        } else if (evidence.deviceUnitId() != null) {
            // RELEASE of an unallocated iPhone and all ACCESSORY movements never claim an IMEI.
            return InventoryTransitionIdempotencyPolicy.Decision.CONFLICT;
        }
        return InventoryTransitionIdempotencyPolicy.decide(locked, operation,
                new InventoryTransitionIdempotencyPolicy.PreviousEvent(
                        evidence.eventKey(), evidence.orderItemId(), evidence.variantId(),
                        evidence.onHandDelta(), evidence.reservedDelta()));
    }
}
