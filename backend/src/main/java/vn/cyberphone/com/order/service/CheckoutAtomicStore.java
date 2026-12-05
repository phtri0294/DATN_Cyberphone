package cyberphone.com.order.service;

import java.time.LocalDateTime;
import cyberphone.com.order.dto.CheckoutQuote;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;

/** CODE0036: storage port for ONE Spring-managed checkout transaction. Never call separately.
 * All changes (order, lines, stock, movements, coupon, owner cart) must roll back together.
 */
public interface CheckoutAtomicStore {
    /** Fail closed if the caller is not joined to the Spring-managed JDBC/JPA transaction. */
    void requireJoinedTransaction();
    CheckoutReplayData commitLocked(CheckoutSubmissionGuard.Observation locked,
            CheckoutWireRequest request, CheckoutQuote quote, LocalDateTime serverNow);
}
