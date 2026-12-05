package cyberphone.com.order.service;

import java.util.List;
import cyberphone.com.order.dto.CheckoutStockSnapshot;

/**
 * Preparatory lock/read port, requires an OUTER @Transactional writer.
 * Caller MUST first lock AppUser with the shared CartUserWriteLock, then
 * lock all InventoryBalance rows once in ascending variantId order.
 * Returned observations alone do not reserve stock or change balances.
 */
public interface CheckoutStockLock {
    List<CheckoutStockSnapshot> lockSortedUniqueVariants(List<Long> variantIds);
}
