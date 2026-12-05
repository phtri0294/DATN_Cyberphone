package cyberphone.com.payment.service.impl;

import cyberphone.com.payment.repository.RefundReadProjection;
import cyberphone.com.payment.repository.RefundRepository;
import cyberphone.com.payment.service.RefundReadService;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Read-only staff refund candidate; controlled bank evidence fields are intentionally omitted. */
@Service
public class RefundReadServiceImpl implements RefundReadService {
    private final RefundRepository refunds;
    private final boolean enabled;

    public RefundReadServiceImpl(RefundRepository refunds,
            @Value("${cyberphone.sprint4.refund-read-enabled:false}") boolean enabled) {
        this.refunds = refunds;
        this.enabled = enabled;
    }

    @Override
    @Transactional(readOnly = true)
    public RefundPage list(int page, int size) {
        requireEnabled();
        validatePage(page, size);
        var result = refunds.findAllReadProjection(PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new RefundPage(result.getContent().stream().map(RefundReadServiceImpl::view).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public RefundItem one(long id) {
        requireEnabled();
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        RefundReadProjection refund = refunds.findReadProjectionById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return view(refund);
    }

    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Refund reads are disabled pending contract and evidence review");
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private static RefundItem view(RefundReadProjection refund) {
        return new RefundItem(Long.toString(refund.getId()), refund.getRefundCode(),
                refund.getOrderId() == null ? null : Long.toString(refund.getOrderId()),
                Long.toString(refund.getPaymentTransactionId()), refund.getRefundReason(), refund.getStatus(),
                money(refund.getRequestedAmount()), money(refund.getApprovedAmount()),
                money(refund.getExecutedAmount()), refund.getCreatedAt(), refund.getDueAt());
    }

    private static String money(BigDecimal value) { return value == null ? null : value.toPlainString(); }
}
