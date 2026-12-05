package cyberphone.com.order.service;

import cyberphone.com.order.entity.SalesOrder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** System marker only; never cancels an unpaid/overdue pickup or releases inventory. */
@Service
public class PickupEscalationService {
    private final EntityManager em;
    private final boolean enabled;

    public PickupEscalationService(EntityManager em,
            @Value("${cyberphone.sprint4.pickup-escalation-enabled:false}") boolean enabled) {
        this.em = em;
        this.enabled = enabled;
    }

    @Transactional
    public boolean markForManager(long orderId, LocalDateTime now) {
        if (!enabled) return false;
        if (orderId < 1 || now == null) return false;
        SalesOrder order = em.find(SalesOrder.class, orderId, LockModeType.PESSIMISTIC_WRITE);
        if (order == null || !eligible(order) || order.getPickupEscalatedAt() != null) return false;
        LocalDateTime dueAt = order.getPickupDueAt() != null ? order.getPickupDueAt()
                : order.getReadyForPickupAt() == null ? null : order.getReadyForPickupAt().plusDays(7);
        if (dueAt == null || now.isBefore(dueAt)) return false;
        order.setPickupEscalatedAt(now);
        order.setUpdatedAt(now);
        em.flush();
        return true;
    }

    private static boolean eligible(SalesOrder order) {
        return "ONLINE".equals(order.getChannel()) && "PICKUP".equals(order.getFulfillmentMethod())
                && "READY_FOR_PICKUP".equals(order.getFulfillmentStatus())
                && "CONFIRMED".equals(order.getOrderStatus()) && "PAID".equals(order.getPaymentStatus());
    }
}
