package cyberphone.com.order.service;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * CODE0052 INTERNAL: conservative JDBC transport signal review, ONLY when a trusted
 * coordinator observed an exception thrown by PlatformTransactionManager.commit().
 * This does not prove SQL Server applied the COMMIT or that the packet reached it.
 * A positive result permits ONLY post-transaction owner-scoped READ reconciliation.
 * The final classification must be validated against the actual SQL Server driver.
 */
public final class CheckoutCommitTransportSignalPolicy {
    public enum Signal { CONNECTION_DROPPED, COMMIT_RESPONSE_TIMEOUT, NOT_VERIFIED }
    private CheckoutCommitTransportSignalPolicy() { }

    public static Signal review(Throwable thrownByCommit) {
        if (thrownByCommit == null) return Signal.NOT_VERIFIED;
        ArrayDeque<Throwable> queue = new ArrayDeque<>();
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        queue.add(thrownByCommit);
        Signal observed = Signal.NOT_VERIFIED;
        int count = 0;
        while (!queue.isEmpty()) {
            if (++count > 64) return Signal.NOT_VERIFIED;
            Throwable next = queue.removeFirst();
            if (!visited.add(next)) continue;
            if (next instanceof SQLException sql) {
                // SQL Server duplicate, constraint and other database errors are NOT an
                // acknowledgement-loss signal, even if another wrapper mentions a timeout.
                if (sql.getErrorCode() != 0) return Signal.NOT_VERIFIED;
                String state = sql.getSQLState();
                Signal candidate;
                if ("08S01".equals(state) || "08006".equals(state))
                    candidate = Signal.CONNECTION_DROPPED;
                else if (sql instanceof SQLTimeoutException && "HYT00".equals(state))
                    candidate = Signal.COMMIT_RESPONSE_TIMEOUT;
                else return Signal.NOT_VERIFIED;
                if (observed != Signal.NOT_VERIFIED && observed != candidate)
                    return Signal.NOT_VERIFIED;
                observed = candidate;
                if (sql.getNextException() != null) queue.addLast(sql.getNextException());
            }
            if (next.getCause() != null) queue.addLast(next.getCause());
        }
        return observed;
    }
}
