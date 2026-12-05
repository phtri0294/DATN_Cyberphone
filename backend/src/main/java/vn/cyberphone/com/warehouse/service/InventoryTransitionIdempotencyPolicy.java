package cyberphone.com.warehouse.service;

import java.util.Objects;

/** Pure CODE0039 candidate for a future atomic InventoryMovement writer.
 * Event keys are SERVER-DERIVED, never accepted from client input.
 * Matching events are only a replay signal, NOT evidence of SQL transaction atomicity.
 * A writer must lock OrderItem, InventoryBalance, DeviceUnit and check the DB UNIQUE
 * UX_InventoryMovement_event_key within ONE transaction before persisting changes.
 */
public final class InventoryTransitionIdempotencyPolicy {
    public enum Decision { APPLY, ALREADY_APPLIED, CONFLICT }
    public record PreviousEvent(String eventKey, long orderItemId, long variantId,
                                int onHandDelta, int reservedDelta) { }
    private InventoryTransitionIdempotencyPolicy() { }

    public static String eventKey(long orderItemId, InventoryReservationTransitionPolicy.Operation operation) {
        if (orderItemId <= 0) throw new IllegalArgumentException("invalid OrderItem id");
        Objects.requireNonNull(operation, "operation");
        return "INVRES:v1:" + orderItemId + ":" + operation.name();
    }

    /** Based ONLY on server-locked row values. For no existing event, plan() enforces ACTIVE
     * and validates balance and IMEI preconditions; duplicates must not mutate the balance.
     * ALREADY_APPLIED requires a matching recorded movement AND matching terminal status.
     */
    public static Decision decide(InventoryReservationTransitionPolicy.Snapshot current,
            InventoryReservationTransitionPolicy.Operation operation, PreviousEvent previous) {
        Objects.requireNonNull(current,"server-locked OrderItem and balance");
        Objects.requireNonNull(operation,"transition operation");
        String key=eventKey(current.orderItemId(), operation);
        if(previous==null) {
            InventoryReservationTransitionPolicy.plan(current, operation);
            return Decision.APPLY;
        }
        String expectedState=operation==InventoryReservationTransitionPolicy.Operation.CONSUME ? "CONSUMED":"RELEASED";
        int quantity=current.quantity();
        if(quantity<=0 || quantity>20 || current.variantId()<=0
                || !key.equals(previous.eventKey())
                || previous.orderItemId()!=current.orderItemId()
                || previous.variantId()!=current.variantId()
                || previous.reservedDelta()!=-quantity
                || previous.onHandDelta()!=(operation==InventoryReservationTransitionPolicy.Operation.CONSUME ? -quantity : 0)
                || !expectedState.equals(current.reservationStatus())
                || current.onHand()<0 || current.reserved()<0 || current.reserved()>current.onHand())
            return Decision.CONFLICT;
        if ("IPHONE".equals(current.productType())) {
            if (quantity!=1) return Decision.CONFLICT;
            if (operation==InventoryReservationTransitionPolicy.Operation.CONSUME) {
                if (!"ASSIGNED".equals(current.allocationStatus())
                        || current.deviceUnitId()==null || current.deviceUnitId()<=0)
                    return Decision.CONFLICT;
            } else if (!"NOT_ASSIGNED".equals(current.allocationStatus())
                    || current.deviceUnitId()!=null) return Decision.CONFLICT;
        } else if ("ACCESSORY".equals(current.productType())) {
            if (!"NOT_ASSIGNED".equals(current.allocationStatus())
                    || current.deviceUnitId()!=null) return Decision.CONFLICT;
        } else return Decision.CONFLICT;
        return Decision.ALREADY_APPLIED;
    }
}
