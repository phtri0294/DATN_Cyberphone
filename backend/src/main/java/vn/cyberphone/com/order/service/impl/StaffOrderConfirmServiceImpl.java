package cyberphone.com.order.service.impl;

import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.order.service.StaffOrderConfirmService;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** B07 opt-in staff state transition. Does not decrement stock or fake payment success. */
@Service
public class StaffOrderConfirmServiceImpl implements StaffOrderConfirmService {
    private final SalesOrderRepository orders;
    private final boolean enabled;

    public StaffOrderConfirmServiceImpl(SalesOrderRepository orders,
            @Value("${cyberphone.sprint3.order-confirm-enabled:false}") boolean enabled) {
        this.orders = orders;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public Confirmation confirm(long id) {
        if (!enabled)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "staff confirm disabled until SQL tests");
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        SalesOrder order = orders.findTopById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"PENDING".equals(order.getOrderStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "not pending");
        if (!"COD".equals(order.getPaymentMethod()) && !"PAID".equals(order.getPaymentStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "QR payment not verified");
        order.setOrderStatus("CONFIRMED");
        order.setConfirmedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        orders.saveAndFlush(order);
        return new Confirmation(order.getId(), order.getOrderCode(), order.getOrderStatus());
    }
}
