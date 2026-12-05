package cyberphone.com.order.service.impl;

import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.OrderItemRepository;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.order.service.BankTransferReportService;
import cyberphone.com.order.service.CancelOrderService;
import cyberphone.com.order.service.SelfOrderReadService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** B07 / UC-ORD-02. Online checkout records the authenticated buyer as createdByUserId. */
@Service
@Transactional(readOnly = true)
public class SelfOrderReadServiceImpl implements SelfOrderReadService {
    private final SalesOrderRepository orders;
    private final OrderItemRepository items;
    private final CancelOrderService cancellations;
    private final BankTransferReportService bankTransfers;

    @Autowired
    public SelfOrderReadServiceImpl(SalesOrderRepository orders, OrderItemRepository items,
            CancelOrderService cancellations, BankTransferReportService bankTransfers) {
        this.orders = orders;
        this.items = items;
        this.cancellations = cancellations;
        this.bankTransfers = bankTransfers;
    }

    public SelfOrderReadServiceImpl(SalesOrderRepository orders, OrderItemRepository items,
            CancelOrderService cancellations) {
        this(orders, items, cancellations, null);
    }

    @Override
    public OrderPage list(long owner, int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var paging = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = orders.findByCreatedByUserIdAndChannel(owner, "ONLINE", paging);
        return new OrderPage(result.getContent().stream().map(SelfOrderReadServiceImpl::summary).toList(),
                page, size, result.getTotalElements());
    }

    @Override
    public Detail detail(long owner, long id) {
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        SalesOrder order = orders.findByIdAndCreatedByUserIdAndChannel(id, owner, "ONLINE")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Line> lines = items.findAllByOrderIdOrderByVariantIdAscIdAsc(id).stream()
                .map(SelfOrderReadServiceImpl::line).toList();
        return new Detail(summary(order), order.getPaymentMethod(), order.getRecipientName(),
                order.getRecipientPhone(), order.getDeliveryAddress(), order.getSubtotal(),
                order.getSkuDiscountTotal(), order.getOrderDiscountTotal(), order.getShippingFee(), lines,
                cancellations.canRequestCancellation(order), order.getCancelReason(), order.getCancelledAt(),
                order.getPaymentReviewStatus(), order.getPaymentReportedAt(),
                bankTransfers != null && bankTransfers.canReport(order),
                "COMPLETED".equals(order.getOrderStatus()) && "PAID".equals(order.getPaymentStatus())
                        && order.getCustomerReceivedAt() != null);
    }

    private static Summary summary(SalesOrder order) {
        return new Summary(order.getId().toString(), order.getOrderCode(), order.getCreatedAt(),
                order.getOrderStatus(), order.getPaymentStatus(), order.getFulfillmentStatus(),
                order.getGrandTotal());
    }

    private static Line line(OrderItem item) {
        return new Line(item.getId().toString(), item.getProductNameSnapshot(), item.getSkuCodeSnapshot(),
                item.getVariantSnapshot(), item.getQuantity(), item.getUnitSellingPrice(), item.getLineTotal());
    }
}
