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

/** Bounded, keyset-paged candidate that marks overdue paid pickups for MANAGER attention. */
@Component
public class PickupEscalationJob {
    private static final Logger log = LoggerFactory.getLogger(PickupEscalationJob.class);
    private static final int BATCH_SIZE = 100;
    private static final int MAX_BATCHES_PER_RUN = 5;

    private final SalesOrderRepository orders;
    private final PickupEscalationService escalation;
    private final boolean enabled;
    private long resumeAfterId;

    public PickupEscalationJob(SalesOrderRepository orders, PickupEscalationService escalation,
            @Value("${cyberphone.sprint4.pickup-escalation-enabled:false}") boolean enabled) {
        this.orders = orders;
        this.escalation = escalation;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${cyberphone.sprint4.pickup-escalation-delay-ms:60000}",
            initialDelayString = "${cyberphone.sprint4.pickup-escalation-delay-ms:60000}")
    public void scheduledRun() { markBatch(); }

    public synchronized int markBatch() {
        if (!enabled) return 0;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime legacyCutoff = now.minusDays(7);
        Long afterId = resumeAfterId;
        int marked = 0;
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            var ids = orders.findPickupEscalationOrderIds(now, legacyCutoff, afterId,
                    PageRequest.of(0, BATCH_SIZE, Sort.unsorted()));
            if (ids.isEmpty()) { resumeAfterId = 0L; break; }
            for (Long id : ids) {
                afterId = id;
                resumeAfterId = id;
                try {
                    if (escalation.markForManager(id, now)) marked++;
                } catch (RuntimeException failure) {
                    log.warn("Pickup escalation candidate failed for orderId={} ({}); it will be retried",
                            id, failure.getClass().getSimpleName());
                }
            }
            if (ids.size() < BATCH_SIZE) { resumeAfterId = 0L; break; }
        }
        return marked;
    }
}
