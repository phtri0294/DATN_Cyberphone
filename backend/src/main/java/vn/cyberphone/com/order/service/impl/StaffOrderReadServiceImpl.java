package cyberphone.com.order.service.impl;

import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.order.service.StaffOrderReadService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** B07 staff READ only. No JPA entities serialized to HTTP. */
@Service
public class StaffOrderReadServiceImpl implements StaffOrderReadService {
    private final SalesOrderRepository orders;

    public StaffOrderReadServiceImpl(SalesOrderRepository orders) {
        this.orders = orders;
    }

    private static OrderData view(SalesOrder order) {
        return new OrderData(order.getId(), order.getOrderCode(), order.getChannel(),
                order.getOrderStatus(), order.getPaymentStatus(), order.getFulfillmentStatus(),
                order.getPaymentMethod(), order.getRecipientName(), order.getRecipientPhone(),
                order.getDeliveryAddress(), order.getGrandTotal(), order.getCreatedAt());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderData> list(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return orders.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))
                .map(StaffOrderReadServiceImpl::view);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderData one(long id) {
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return view(orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }
}
