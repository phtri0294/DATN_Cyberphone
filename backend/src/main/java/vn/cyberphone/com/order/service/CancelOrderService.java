package cyberphone.com.order.service;

import cyberphone.com.discount.entity.Discount;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.OrderItemRepository;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.warehouse.entity.InventoryMovement;
import cyberphone.com.warehouse.service.InventoryReservationTransitionPolicy;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

@Service
public class CancelOrderService {
    public record Cancellation(long id, String orderStatus) {}

    private final EntityManager em;
    private final OrderItemRepository items;
    private final boolean enabled;
    private final boolean qrExpiryEnabled;

    public CancelOrderService(EntityManager em, OrderItemRepository items,
            @Value("${cyberphone.sprint4.order-cancel-enabled:false}") boolean enabled,
            @Value("${cyberphone.sprint4.qr-expiry-enabled:false}") boolean qrExpiryEnabled) {
        this.em = em;
        this.items = items;
        this.enabled = enabled;
        this.qrExpiryEnabled = qrExpiryEnabled;
    }

    @Transactional
    public Cancellation cancel(long id, long actor, boolean self, String reason) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        if (id < 1 || actor < 1 || reason == null || reason.isBlank() || reason.strip().length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);

        // Confirm and IMEI assignment also lock the parent order before changing its state.
        SalesOrder order = em.find(SalesOrder.class, id, PESSIMISTIC_WRITE);
        if (order == null || (self && (!"ONLINE".equals(order.getChannel())
                || !Objects.equals(order.getCreatedByUserId(), actor))))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"ONLINE".equals(order.getChannel())) throw conflict("online orders only");
        if ("CANCELLED".equals(order.getOrderStatus())) return new Cancellation(id, "CANCELLED");
        if (!canRequestCancellation(order))
            throw conflict("order state does not permit direct cancellation");

        LocalDateTime now = LocalDateTime.now();
        List<OrderItem> lines = items.findAllByOrderIdOrderByVariantIdAscIdAsc(id);
        if (lines.isEmpty()) throw conflict("order has no reserved items");
        releaseReservations(order, lines, actor, now);
        order.setOrderStatus("CANCELLED");
        order.setCancelledAt(now);
        order.setUpdatedAt(now);
        order.setCancelReason(reason.strip());
        em.flush();
        return new Cancellation(id, order.getOrderStatus());
    }

    /** Internal scheduler candidate; actor is NULL because this is a system transition. */
    @Transactional
    public boolean expireUnverifiedBankTransfer(long orderId, LocalDateTime now) {
        if (!qrExpiryEnabled) return false;
        if (orderId < 1 || now == null) return false;
        SalesOrder order = em.find(SalesOrder.class, orderId, PESSIMISTIC_WRITE);
        if (order == null || !isUnverifiedBankTransfer(order) || !deadlineReached(order, now)) return false;

        List<OrderItem> lines = items.findAllByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) throw conflict("expired order has no reserved items");
        releaseReservations(order, lines, null, now);
        order.setOrderStatus("CANCELLED");
        order.setPaymentReviewStatus("EXPIRED");
        order.setCancelledAt(now);
        order.setCancelReason("Bank transfer verification window expired");
        order.setUpdatedAt(now);
        em.flush();
        return true;
    }

    private void releaseReservations(SalesOrder order, List<OrderItem> lines, Long actor, LocalDateTime now) {
        for (OrderItem line : lines) releaseLine(line, actor, now);
        releaseCoupon(order, now);
    }

    private static boolean isUnverifiedBankTransfer(SalesOrder order) {
        return "ONLINE".equals(order.getChannel())
                && "BANK_TRANSFER".equals(order.getPaymentMethod())
                && "UNPAID".equals(order.getPaymentStatus())
                && "PENDING".equals(order.getOrderStatus())
                && "NOT_STARTED".equals(order.getFulfillmentStatus())
                && (("NOT_REPORTED".equals(order.getPaymentReviewStatus())
                        && order.getPaymentReportedAt() == null)
                    || ("CUSTOMER_REPORTED".equals(order.getPaymentReviewStatus())
                        && order.getPaymentReportedAt() != null));
    }

    private static boolean deadlineReached(SalesOrder order, LocalDateTime now) {
        LocalDateTime due;
        if ("CUSTOMER_REPORTED".equals(order.getPaymentReviewStatus())) {
            due = order.getVerificationDueAt();
        } else {
            due = order.getPaymentDueAt() != null ? order.getPaymentDueAt()
                    : order.getCreatedAt() == null ? null : order.getCreatedAt().plusMinutes(30);
        }
        return due != null && !now.isBefore(due);
    }

    public boolean canRequestCancellation(SalesOrder order) {
        boolean paymentEligible = "COD".equals(order.getPaymentMethod())
                || ("BANK_TRANSFER".equals(order.getPaymentMethod())
                && "NOT_REPORTED".equals(order.getPaymentReviewStatus()));
        return enabled && "ONLINE".equals(order.getChannel()) && "PENDING".equals(order.getOrderStatus())
                && "UNPAID".equals(order.getPaymentStatus()) && "NOT_STARTED".equals(order.getFulfillmentStatus())
                && order.getPaymentReportedAt() == null && paymentEligible;
    }

    private void releaseLine(OrderItem line, Long actor, LocalDateTime now) {
        InventoryBalance stock = em.find(InventoryBalance.class, line.getVariantId(), PESSIMISTIC_WRITE);
        if (stock == null || stock.getOnHand() == null || stock.getReserved() == null
                || line.getQuantity() == null || line.getVariantIdRef() == null
                || line.getVariantIdRef().getProductIdRef() == null) throw conflict("invalid reserved item");
        var snapshot = new InventoryReservationTransitionPolicy.Snapshot(line.getId(), line.getVariantId(),
                line.getVariantIdRef().getProductIdRef().getProductType(), line.getQuantity(),
                line.getReservationStatus(), line.getAllocationStatus(), line.getDeviceUnitId(),
                stock.getOnHand(), stock.getReserved());
        InventoryReservationTransitionPolicy.Plan plan;
        try {
            plan = InventoryReservationTransitionPolicy.plan(snapshot, InventoryReservationTransitionPolicy.Operation.RELEASE);
        } catch (IllegalStateException invalid) {
            throw conflict(invalid.getMessage());
        }
        stock.setReserved(plan.nextReserved());
        stock.setUpdatedAt(now);
        line.setReservationStatus(plan.nextReservationStatus());
        line.setReservationReleasedAt(now);

        InventoryMovement movement = new InventoryMovement();
        movement.setEventKey("CANCEL_RELEASE_" + line.getId());
        movement.setVariantId(line.getVariantId());
        movement.setOrderItemId(line.getId());
        movement.setMovementType("RELEASE");
        movement.setOnHandDelta(plan.onHandDelta());
        movement.setReservedDelta(plan.reservedDelta());
        movement.setPerformedBy(actor);
        movement.setCreatedAt(now);
        em.persist(movement);
    }

    private void releaseCoupon(SalesOrder order, LocalDateTime now) {
        if (order.getDiscountId() == null && "NONE".equals(order.getCouponStatus())) return;
        if (order.getDiscountId() == null || !"HELD".equals(order.getCouponStatus()))
            throw conflict("invalid coupon hold");
        Discount coupon = em.find(Discount.class, order.getDiscountId(), PESSIMISTIC_WRITE);
        if (coupon == null || coupon.getUsageCount() == null || coupon.getUsageCount() < 1)
            throw conflict("missing coupon usage");
        coupon.setUsageCount(coupon.getUsageCount() - 1);
        coupon.setUpdatedAt(now);
        order.setCouponStatus("RELEASED");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
