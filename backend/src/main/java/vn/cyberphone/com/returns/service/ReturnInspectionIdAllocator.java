package cyberphone.com.returns.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * V3.6 defines ReturnInspection.id as a non-IDENTITY BIGINT but has no sequence.
 * This serialized allocator uses the PK range lock; it is a candidate and requires
 * SQL Server concurrency verification before the fulfillment write flag is enabled.
 */
@Component
public final class ReturnInspectionIdAllocator {
    private final JdbcTemplate jdbc;
    public ReturnInspectionIdAllocator(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public long next() {
        Long next = jdbc.queryForObject(
                "SELECT COALESCE(MAX([id]), CONVERT(BIGINT, 0)) + 1 " +
                "FROM [dbo].[ReturnInspection] WITH (UPDLOCK, HOLDLOCK)", Long.class);
        if (next == null || next <= 0) throw new IllegalStateException("ReturnInspection id allocation failed");
        return next;
    }
}
