package cyberphone.com.warehouse.service;

import java.util.Objects;

/** CODE0037 pure candidate; no persistence, no warehouse mutation and no payment decisions.
 * Any future writer must lock InventoryBalance + OrderItem + DeviceUnit consistently,
 * write InventoryMovement with UNIQUE(event_key), and commit all changes together.
 * Do not use for partial dispatch/return or free/rebind a previously assigned IMEI.
 */
public final class InventoryReservationTransitionPolicy {
    public enum Operation { CONSUME, RELEASE }
    public record Snapshot(long orderItemId, long variantId, String productType, int quantity,
            String reservationStatus, String allocationStatus, Long deviceUnitId,
            int onHand, int reserved) { }
    public record Plan(String nextReservationStatus, int onHandDelta, int reservedDelta,
            int nextOnHand, int nextReserved) { }
    private InventoryReservationTransitionPolicy() { }

    public static Plan plan(Snapshot before, Operation operation) {
        Objects.requireNonNull(before, "server-locked snapshot");
        Objects.requireNonNull(operation, "requested transition");
        if (before.orderItemId()<=0 || before.variantId()<=0 || before.quantity()<=0
                || before.quantity()>20 || before.onHand()<0 || before.reserved()<0
                || before.reserved()>before.onHand()
                || !"ACTIVE".equals(before.reservationStatus())
                || before.reserved()<before.quantity())
            throw new IllegalStateException("not an active, fully-reserved OrderItem");
        if ("IPHONE".equals(before.productType())) {
            if (before.quantity()!=1)
                throw new IllegalStateException("iPhone OrderItem must represent one device");
            if (operation==Operation.CONSUME) {
                if (!"ASSIGNED".equals(before.allocationStatus())
                        || before.deviceUnitId()==null || before.deviceUnitId()<=0)
                    throw new IllegalStateException("iPhone needs verified IMEI allocation before consume");
            } else if (!"NOT_ASSIGNED".equals(before.allocationStatus())
                    || before.deviceUnitId()!=null) {
                throw new IllegalStateException("assigned IMEI must be unbound in a reviewed workflow before release");
            }
        } else if ("ACCESSORY".equals(before.productType())) {
            if (before.deviceUnitId()!=null || !"NOT_ASSIGNED".equals(before.allocationStatus()))
                throw new IllegalStateException("accessory cannot claim an IMEI allocation");
        } else throw new IllegalStateException("unknown product type");
        int onHandDelta=operation==Operation.CONSUME ? -before.quantity() : 0;
        int reservedDelta=-before.quantity();
        int afterOnHand=Math.addExact(before.onHand(),onHandDelta);
        int afterReserved=Math.addExact(before.reserved(),reservedDelta);
        if (afterOnHand<0 || afterReserved<0 || afterReserved>afterOnHand)
            throw new IllegalStateException("invalid warehouse balance after transition");
        return new Plan(operation==Operation.CONSUME?"CONSUMED":"RELEASED",
                onHandDelta,reservedDelta,afterOnHand,afterReserved);
    }
}
