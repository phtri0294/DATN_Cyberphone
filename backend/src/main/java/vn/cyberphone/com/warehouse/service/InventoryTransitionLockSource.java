package cyberphone.com.warehouse.service;

import cyberphone.com.warehouse.dto.InventoryLockedContext;

/** Caller MUST already hold one active database transaction; this interface does not start one.
 * Lock order: OrderItem -> InventoryBalance -> DeviceUnit, no HTTP/service wiring yet.
 */
public interface InventoryTransitionLockSource {
    InventoryLockedContext lockForInternalReview(long orderItemId);
}
