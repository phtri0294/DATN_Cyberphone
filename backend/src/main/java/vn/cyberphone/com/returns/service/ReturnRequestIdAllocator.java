package cyberphone.com.returns.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** ReturnRequest has a manual BIGINT key and no V3.6 sequence. */
@Component
public final class ReturnRequestIdAllocator {
    private final JdbcTemplate jdbc;
    public ReturnRequestIdAllocator(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public long next() {
        Long next = jdbc.queryForObject("SELECT COALESCE(MAX([id]), CONVERT(BIGINT, 0)) + 1 " +
                "FROM [dbo].[ReturnRequest] WITH (UPDLOCK, HOLDLOCK)", Long.class);
        if (next == null || next <= 0) throw new IllegalStateException("ReturnRequest id allocation failed");
        return next;
    }
}
