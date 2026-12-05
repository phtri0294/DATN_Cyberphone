package cyberphone.com.order.repository.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutStockSnapshot;
import cyberphone.com.order.service.CheckoutStockLock;
import cyberphone.com.warehouse.entity.InventoryBalance;

/** JPA pessimistic stock locking candidate. NOT a reservation/writer/HTTP endpoint. */
public final class JpaCheckoutStockLock implements CheckoutStockLock {
    private final EntityManager entityManager;
    public JpaCheckoutStockLock(EntityManager entityManager) {
        this.entityManager=Objects.requireNonNull(entityManager,"entityManager");
    }
    @Override public List<CheckoutStockSnapshot> lockSortedUniqueVariants(List<Long> ids) {
        Objects.requireNonNull(ids,"ordered variants");
        if (ids.isEmpty()) throw new IllegalArgumentException("cart empty");
        // Validate the WHOLE sequence before locking any row (fail without partial locks).
        long previous=0;
        for (Long item:ids) {
            if (item==null || item<=previous)
                throw new IllegalArgumentException("variant ids must be positive, strictly ascending and unique");
            previous=item;
        }
        List<CheckoutStockSnapshot> snapshots=new ArrayList<>();
        for (Long id:ids) {
            InventoryBalance balance=entityManager.find(InventoryBalance.class,id,LockModeType.PESSIMISTIC_WRITE);
            if (balance==null || balance.getOnHand()==null || balance.getReserved()==null
                    || balance.getVersion()==null || balance.getVariantId()==null
                    || balance.getVariantId().longValue()!=id)
                throw new IllegalStateException("missing/inconsistent locked inventory balance");
            int hand=balance.getOnHand(), reserved=balance.getReserved(), version=balance.getVersion();
            if (hand<0 || reserved<0 || reserved>hand || version<0)
                throw new IllegalStateException("invalid locked stock counters");
            snapshots.add(new CheckoutStockSnapshot(id,hand,reserved,hand-reserved,version));
        }
        return List.copyOf(snapshots);
    }
}
