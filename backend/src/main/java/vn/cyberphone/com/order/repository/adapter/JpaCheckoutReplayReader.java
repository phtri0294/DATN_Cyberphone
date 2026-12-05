package cyberphone.com.order.repository.adapter;

import java.util.Objects;
import java.util.Optional;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.order.service.CheckoutReplayService;

/** ONLY owner-scoped read; no insert/flush, never return another user's order. */
public final class JpaCheckoutReplayReader implements CheckoutReplayService.OwnerScopedReader {
    private final SalesOrderRepository orders;
    public JpaCheckoutReplayReader(SalesOrderRepository orders) {
        this.orders=Objects.requireNonNull(orders);
    }
    @Override public Optional<CheckoutReplayService.StoredOrder> findByOwnerAndKey(
            long ownerId,String scopedKey) {
        if (ownerId<=0 || scopedKey==null || scopedKey.isBlank())
            throw new IllegalArgumentException("invalid owner scoped lookup");
        return orders.findByRequestKeyAndCreatedByUserId(scopedKey,ownerId).map(order -> project(order,ownerId,scopedKey));
    }
    private static CheckoutReplayService.StoredOrder project(SalesOrder order,long ownerId,String scopedKey) {
        if (order.getId()==null || order.getCreatedByUserId()==null
                || order.getCreatedByUserId().longValue()!=ownerId
                || !scopedKey.equals(order.getRequestKey()))
            throw new IllegalStateException("inconsistent order ownership");
        CheckoutReplayData data=new CheckoutReplayData(order.getId(),order.getOrderCode(),
                order.getOrderStatus(),order.getPaymentStatus(),order.getFulfillmentStatus());
        return new CheckoutReplayService.StoredOrder(order.getId(),ownerId,scopedKey,
                order.getRequestHash(),data);
    }
}
