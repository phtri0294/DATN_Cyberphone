package cyberphone.com.order.service;

import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.SalesOrderRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Read-only work queue. Mutations remain separate guarded transitions. */
@Service
@Transactional(readOnly = true)
public class FulfillmentQueueService {
    private static final List<String> OPEN = List.of("NOT_STARTED", "PREPARING",
            "READY_FOR_PICKUP", "IN_TRANSIT", "DELIVERED", "DELIVERY_FAILED", "RETURN_PENDING", "RETURN_RECEIVED");

    public record Item(String orderId, String orderCode, String orderStatus, String paymentStatus,
            String paymentMethod, String fulfillmentStatus, String fulfillmentMethod, LocalDateTime createdAt,
            LocalDateTime readyForPickupAt, LocalDateTime pickupDueAt, LocalDateTime pickupEscalatedAt,
            LocalDateTime shippedAt, LocalDateTime deliveryFailedAt) {}
    public record Queue(List<Item> items, int page, int size, long totalElements, int totalPages) {}

    private final SalesOrderRepository orders;
    public FulfillmentQueueService(SalesOrderRepository orders) { this.orders = orders; }

    public Queue list(int page, int size, String status) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        List<String> filter = status == null || status.isBlank() ? OPEN : OPEN.stream()
                .filter(value -> value.equals(status)).toList();
        if (filter.isEmpty()) {
            if (status != null && !status.isBlank() && !OPEN.contains(status))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported fulfillment status");
            return new Queue(List.of(), page, size, 0, 0);
        }
        var result = orders.findByFulfillmentStatusInOrderByCreatedAtAscIdAsc(filter,
                PageRequest.of(page, size, Sort.unsorted()));
        return new Queue(result.getContent().stream().map(FulfillmentQueueService::item).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private static Item item(SalesOrder order) {
        return new Item(Long.toString(order.getId()), order.getOrderCode(), order.getOrderStatus(),
                order.getPaymentStatus(), order.getPaymentMethod(), order.getFulfillmentStatus(), order.getFulfillmentMethod(),
                order.getCreatedAt(), order.getReadyForPickupAt(), order.getPickupDueAt(),
                order.getPickupEscalatedAt(), order.getShippedAt(),
                order.getDeliveryFailedAt());
    }
}
