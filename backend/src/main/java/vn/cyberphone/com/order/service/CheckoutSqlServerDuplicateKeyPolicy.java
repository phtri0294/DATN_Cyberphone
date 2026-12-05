package cyberphone.com.order.service;

import java.sql.SQLException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;

/** Fail-closed source classification for SQL Server duplicate-key diagnostics.
 * NOT an HTTP mapper. A verified request-key violation still requires rollback
 * completion followed by owner-scoped read in a different transaction.
 * SQL Server localization/driver variations MUST be integration-tested before use.
 */
public final class CheckoutSqlServerDuplicateKeyPolicy {
    public enum Kind { VERIFIED_ORDER_REQUEST_KEY, OTHER_UNIQUE, NOT_VERIFIED }
    // The index name must appear in the SQL Server diagnostic HEADER, not just
    // inside the duplicate value supplied by a client (e.g. their request key).
    private static final Pattern INDEX_2601 = Pattern.compile(
            "(?is)^\\s*Cannot\\s+insert\\s+duplicate\\s+key\\s+row\\s+in\\s+object\\s+['\"](?:dbo\\.)?SalesOrder['\"]\\s+with\\s+unique\\s+index\\s+['\"]UX_SalesOrder_request_key['\"]");
    private static final Pattern CONSTRAINT_2627 = Pattern.compile(
            "(?is)^\\s*Violation\\s+of\\s+UNIQUE\\s+KEY\\s+constraint\\s+['\"]UX_SalesOrder_request_key['\"].*?\\bobject\\s+['\"](?:dbo\\.)?SalesOrder['\"]");
    private CheckoutSqlServerDuplicateKeyPolicy() { }

    /** Traverses JDBC nextException and wrapper causes, with identity-based cycle protection.
     * A SQLSTATE by itself, any duplicate value text or any unique index OTHER than
     * UX_SalesOrder_request_key are explicitly insufficient for recovery classification.
     */
    public static Kind classify(Throwable failure) {
        if (failure==null) return Kind.NOT_VERIFIED;
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        java.util.ArrayDeque<Throwable> todo=new java.util.ArrayDeque<>();
        todo.add(failure);
        boolean sawOtherUnique=false;
        // CODE0062: mixing a request-key duplicate with another SQL Server
        // failure (deadlock, FK violation, timeout, etc.) is NOT verified-only
        // duplicate evidence, even when it appears in JDBC nextException.
        boolean sawConflictingSqlFailure=false;
        boolean sawVerifiedRequestKey=false;
        int inspected=0;
        while (!todo.isEmpty() && inspected++<64) {
            Throwable current=todo.removeFirst();
            if (!visited.add(current)) continue;
            if (current instanceof SQLException sql) {
                int code=sql.getErrorCode();
                if (code==2601 || code==2627) {
                    String message=sql.getMessage();
                    if (message!=null && ((code==2601 && INDEX_2601.matcher(message).find())
                            || (code==2627 && CONSTRAINT_2627.matcher(message).find())))
                        sawVerifiedRequestKey=true;
                    else sawOtherUnique=true;
                } else if (code != 0) {
                    sawConflictingSqlFailure=true;
                }
                if (sql.getNextException()!=null && !visited.contains(sql.getNextException()))
                    todo.addLast(sql.getNextException());
            }
            if (current.getCause()!=null && !visited.contains(current.getCause()))
                todo.addLast(current.getCause());
        }
        // Exhausting the inspection budget is ambiguous: a later SQLException could
        // contain a DIFFERENT unique violation. Never grant replay for a partial chain.
        if (!todo.isEmpty()) return Kind.NOT_VERIFIED;
        // Mixed JDBC duplicate diagnostics are ambiguous, never authorize replay.
        // A mixed non-duplicate SQL error defeats unique-only replay proof.
        if (sawConflictingSqlFailure) return Kind.NOT_VERIFIED;
        if (sawOtherUnique) return Kind.OTHER_UNIQUE;
        return sawVerifiedRequestKey ? Kind.VERIFIED_ORDER_REQUEST_KEY : Kind.NOT_VERIFIED;
    }
}
