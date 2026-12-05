package cyberphone.com.warehouse.service;

import java.util.Optional;

/** Server-only event lookup. Must be called after row locks in the caller's existing TX. */
public interface InventoryTransitionEvidenceSource {
    Optional<InventoryTransitionReplayEvidencePolicy.MovementEvidence> readWithinLockedTransaction(
            long orderItemId, InventoryReservationTransitionPolicy.Operation operation);
}
