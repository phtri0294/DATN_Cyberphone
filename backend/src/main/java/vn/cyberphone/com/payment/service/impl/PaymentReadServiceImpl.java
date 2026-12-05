package cyberphone.com.payment.service.impl;

import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.payment.entity.PaymentTransaction;
import cyberphone.com.payment.repository.PaymentTransactionRepository;
import cyberphone.com.payment.service.PaymentReadService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Role-gated payment projections. Controlled bank evidence references are not exposed here. */
@Service
@Transactional(readOnly = true)
public class PaymentReadServiceImpl implements PaymentReadService {
    private final SalesOrderRepository orders;
    private final PaymentTransactionRepository payments;

    public PaymentReadServiceImpl(SalesOrderRepository orders, PaymentTransactionRepository payments) {
        this.orders = orders;
        this.payments = payments;
    }

    @Override
    public PaymentPage forOrder(long orderId, int page, int size) {
        if (orderId < 1 || page < 0 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (!orders.existsById(orderId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var result = payments.findByOrderIdOrderByCreatedAtDescIdDesc(orderId,
                PageRequest.of(page, size, Sort.unsorted()));
        return new PaymentPage(Long.toString(orderId), result.getContent().stream()
                .map(PaymentReadServiceImpl::row).toList(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public PaymentRow one(long paymentId) {
        if (paymentId < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return payments.findById(paymentId).map(PaymentReadServiceImpl::row)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static PaymentRow row(PaymentTransaction payment) {
        return new PaymentRow(Long.toString(payment.getId()), payment.getTransactionCode(),
                payment.getPaymentMethod(), payment.getPaymentSource(), payment.getStatus(),
                payment.getReconciliationStatus(), payment.getAmount().toPlainString(),
                payment.getAppliedAmount().toPlainString(), payment.getBankReceivedAt(),
                payment.getConfirmedAt());
    }
}
