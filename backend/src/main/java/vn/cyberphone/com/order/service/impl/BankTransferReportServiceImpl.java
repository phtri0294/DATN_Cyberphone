package cyberphone.com.order.service.impl;

import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.order.service.BankTransferReportService;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Customer notification only. This service never records or verifies received money. */
@Service
public class BankTransferReportServiceImpl implements BankTransferReportService {
    private final SalesOrderRepository orders;
    private final boolean enabled;

    public BankTransferReportServiceImpl(SalesOrderRepository orders,
            @Value("${cyberphone.sprint4.payment-report-enabled:false}") boolean enabled) {
        this.orders = orders;
        this.enabled = enabled;
    }

    @Override
    public boolean canReport(SalesOrder order) {
        return enabled && order != null && "ONLINE".equals(order.getChannel())
                && "BANK_TRANSFER".equals(order.getPaymentMethod())
                && "UNPAID".equals(order.getPaymentStatus())
                && "PENDING".equals(order.getOrderStatus())
                && "NOT_REPORTED".equals(order.getPaymentReviewStatus())
                && !Boolean.TRUE.equals(order.getVerificationExtensionUsed())
                && order.getPaymentReportedAt() == null && order.getCreatedAt() != null
                && !LocalDateTime.now().isAfter(order.getPaymentDueAt() != null
                    ? order.getPaymentDueAt() : order.getCreatedAt().plusMinutes(30));
    }

    @Override
    @Transactional
    public ReportedOrder report(long actorUserId, long orderId) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Bank transfer reporting is disabled pending contract and integration review");
        if (actorUserId <= 0 || orderId <= 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        SalesOrder order = orders.findTopById(orderId).orElse(null);
        if (order == null || !Objects.equals(order.getCreatedByUserId(), actorUserId)
                || !"ONLINE".equals(order.getChannel()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        LocalDateTime now = LocalDateTime.now();
        if (!"BANK_TRANSFER".equals(order.getPaymentMethod())
                || !"UNPAID".equals(order.getPaymentStatus())
                || !"PENDING".equals(order.getOrderStatus())
                || !"NOT_REPORTED".equals(order.getPaymentReviewStatus())
                || Boolean.TRUE.equals(order.getVerificationExtensionUsed())
                || order.getPaymentReportedAt() != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order is not eligible for a first bank transfer report");
        LocalDateTime initialDue = order.getPaymentDueAt() != null
                ? order.getPaymentDueAt() : order.getCreatedAt().plusMinutes(30);
        if (now.isAfter(initialDue))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment reporting window has expired");

        order.setPaymentReportedAt(now);
        order.setPaymentReviewStatus("CUSTOMER_REPORTED");
        order.setVerificationExtensionUsed(true);
        order.setVerificationDueAt(order.getCreatedAt().plusMinutes(45));
        order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        return new ReportedOrder(Long.toString(order.getId()), order.getOrderCode(),
                order.getPaymentStatus(), order.getPaymentReviewStatus(),
                order.getPaymentReportedAt(), order.getVerificationDueAt());
    }

    @Override
    @Transactional(readOnly = true)
    public QueuePage reconciliationQueue(int page, int size) {
        if (page < 0 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Page<SalesOrder> result = orders
                .findByChannelAndPaymentMethodAndPaymentReviewStatusAndPaymentStatusOrderByPaymentReportedAtAscIdAsc(
                        "ONLINE", "BANK_TRANSFER", "CUSTOMER_REPORTED", "UNPAID",
                        PageRequest.of(page, size, Sort.unsorted()));
        return new QueuePage(result.getContent().stream().map(order -> new QueueItem(
                Long.toString(order.getId()), order.getOrderCode(), order.getPaymentReportedAt(),
                order.getVerificationDueAt(), order.getGrandTotal().toPlainString())).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
