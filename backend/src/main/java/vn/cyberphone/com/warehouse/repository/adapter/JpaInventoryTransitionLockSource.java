package cyberphone.com.warehouse.repository.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.warehouse.dto.InventoryLockedContext;
import cyberphone.com.warehouse.entity.DeviceUnit;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.warehouse.service.InventoryReservationTransitionPolicy;
import cyberphone.com.warehouse.service.InventoryCatalogEvidencePolicy;
import cyberphone.com.warehouse.service.InventoryTransitionLockSource;

/** CODE0041 lock/read candidate. NO persist/save/merge/remove; NOT registered as API or bean.
 * Locks OrderItem -> InventoryBalance -> optional DeviceUnit, using PESSIMISTIC_WRITE.
 * ProductVariant and Product type metadata are READ ONLY without a row lock: a real writer
 * requires approved G3 state/lock/version rules for these rows too before mutating.
 * No @Transactional here: caller's ONE transaction must hold locks until it commits.
 */
public final class JpaInventoryTransitionLockSource implements InventoryTransitionLockSource {
    private final EntityManager em;
    public JpaInventoryTransitionLockSource(EntityManager em) {
        this.em = Objects.requireNonNull(em, "EntityManager");
    }

    @Override public InventoryLockedContext lockForInternalReview(long orderItemId) {
        if (orderItemId <= 0) throw new IllegalArgumentException("invalid OrderItem id");
        if (!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("warehouse lock review requires caller transaction");
        OrderItem item = em.find(OrderItem.class, orderItemId, LockModeType.PESSIMISTIC_WRITE);
        if (item == null || item.getId() == null || item.getId() != orderItemId
                || item.getOrderId() == null || item.getOrderId() <= 0
                || item.getVariantId() == null || item.getVariantId() <= 0
                || item.getQuantity() == null || item.getQuantity() <= 0 || item.getQuantity() > 20
                || item.getReservationStatus() == null || item.getAllocationStatus() == null
                || (item.getDeviceUnitId() != null && item.getDeviceUnitId() <= 0))
            throw new IllegalStateException("missing or inconsistent locked OrderItem");

        long variantId = item.getVariantId();
        InventoryBalance balance = em.find(InventoryBalance.class, variantId, LockModeType.PESSIMISTIC_WRITE);
        if (balance == null || balance.getVariantId() == null || balance.getVariantId() != variantId
                || balance.getOnHand() == null || balance.getReserved() == null
                || balance.getVersion() == null)
            throw new IllegalStateException("missing or inconsistent locked InventoryBalance");

        InventoryLockedContext.DeviceFacts deviceFacts = null;
        Long deviceId = item.getDeviceUnitId();
        if (deviceId != null) {
            DeviceUnit unit = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            if (unit == null || unit.getId() == null || !deviceId.equals(unit.getId())
                    || unit.getVariantId() == null || unit.getVariantId() != variantId)
                throw new IllegalStateException("missing or cross-SKU locked DeviceUnit");
            deviceFacts = new InventoryLockedContext.DeviceFacts(unit.getId(), unit.getVariantId(),
                    unit.getImei(), unit.getStatus(), unit.getConditionStatus());
        }
        // Product/variant metadata used ONLY for review; never for a write decision.
        ProductVariant variant = em.find(ProductVariant.class, variantId, LockModeType.NONE);
        if (variant == null || variant.getId() == null || variant.getId() != variantId
                || variant.getProductId() == null || variant.getProductId() <= 0)
            throw new IllegalStateException("inconsistent ProductVariant reference");
        Product product = em.find(Product.class, variant.getProductId(), LockModeType.NONE);
        if (product == null || product.getId() == null
                || !variant.getProductId().equals(product.getId()))
            throw new IllegalStateException("inconsistent Product reference");
        // Inspect catalog linkage and metadata, but DO NOT grant write authority from it.
        // NONE lock leaves ProductVariant/Product mutable by another transaction.
        var catalogEvidence = InventoryCatalogEvidencePolicy.inspectUnprotectedMetadata(
                variantId, variant, product);
        var snapshot = new InventoryReservationTransitionPolicy.Snapshot(
                orderItemId, variantId, catalogEvidence.productType(), item.getQuantity(),
                item.getReservationStatus(), item.getAllocationStatus(), deviceId,
                balance.getOnHand(), balance.getReserved());
        return new InventoryLockedContext(item.getOrderId(), snapshot, balance.getVersion(), deviceFacts);
    }
}
