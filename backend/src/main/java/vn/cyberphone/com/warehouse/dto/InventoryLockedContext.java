package cyberphone.com.warehouse.dto;

import java.util.Objects;
import cyberphone.com.warehouse.service.InventoryReservationTransitionPolicy;

/** CODE0041 internal, immutable, server-sourced *review* snapshot. Not a permission to mutate.
 * Product type and DeviceUnit labels remain subject to unsigned G3 warehouse contract.
 */
public record InventoryLockedContext(
        long orderId,
        InventoryReservationTransitionPolicy.Snapshot reservation,
        int stockVersion,
        DeviceFacts device) {
    public record DeviceFacts(long id, long variantId, String imei,
                              String status, String conditionStatus) {
        public DeviceFacts {
            if (id <= 0 || variantId <= 0 || imei == null || !imei.matches("[0-9]{15}")
                    || status == null || status.isBlank() || conditionStatus == null
                    || conditionStatus.isBlank())
                throw new IllegalStateException("incomplete locked IMEI evidence");
        }
    }
    public InventoryLockedContext {
        Objects.requireNonNull(reservation, "server-locked reservation");
        if (orderId <= 0 || reservation.orderItemId() <= 0 || reservation.variantId() <= 0
                || reservation.quantity() <= 0 || reservation.quantity() > 20
                || reservation.productType() == null || reservation.reservationStatus() == null
                || reservation.allocationStatus() == null || stockVersion < 0
                || reservation.onHand() < 0 || reservation.reserved() < 0
                || reservation.reserved() > reservation.onHand())
            throw new IllegalStateException("incomplete locked reservation context");
        if (reservation.deviceUnitId() == null && device != null)
            throw new IllegalStateException("unexpected IMEI evidence");
        if (reservation.deviceUnitId() != null && (device == null
                || reservation.deviceUnitId() != device.id()
                || reservation.variantId() != device.variantId()))
            throw new IllegalStateException("IMEI not owned by locked SKU");
    }
}
