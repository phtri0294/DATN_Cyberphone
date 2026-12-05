package cyberphone.com.order.service;

import cyberphone.com.order.repository.SalesOrderRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fail-closed scheduler candidate for expired, still-unpaid online bank transfers. */
@Component
public class QrExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(QrExpiryJob.class);
    private static final int BATCH_SIZE = 100;
    private static final int MAX_BATCHES_PER_RUN = 5;

    private final SalesOrderRepository orders;
    private final CancelOrderService cancellation;
    private final boolean enabled;
    private long resumeAfterId;

    public QrExpiryJob(SalesOrderRepository orders, CancelOrderService cancellation,
            @Value("${cyberphone.sprint4.qr-expiry-enabled:false}") boolean enabled) {
        this.orders = orders;
        this.cancellation = cancellation;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${cyberphone.sprint4.qr-expiry-delay-ms:60000}",
            initialDelayString = "${cyberphone.sprint4.qr-expiry-delay-ms:60000}")
    public void scheduledRun() { expireBatch(); }

    /** Public for controlled invocation by a future ops adapter; no endpoint is exposed. */
    public synchronized int expireBatch() {
        if (!enabled) return 0;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime initialCutoff = now.minusMinutes(30);
        Long afterId = resumeAfterId;
        int expired = 0;
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            var ids = orders.findExpiredUnpaidBankTransferOrderIds(now, initialCutoff, afterId,
                    PageRequest.of(0, BATCH_SIZE, Sort.unsorted()));
            if (ids.isEmpty()) {
                resumeAfterId = 0L;
                break;
            }
            for (Long id : ids) {
                afterId = id;
                resumeAfterId = id;
                try {
                    if (cancellation.expireUnverifiedBankTransfer(id, now)) expired++;
                } catch (RuntimeException failure) {
                    // Leave the row unchanged; the next scheduler run can retry after operators inspect it.
                    log.warn("QR expiry candidate failed for orderId={} ({}); it will be retried",
                            id, failure.getClass().getSimpleName());
                }
            }
            if (ids.size() < BATCH_SIZE) {
                resumeAfterId = 0L;
                break;
            }
        }
        return expired;
    }
}
