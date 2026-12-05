package cyberphone.com.common.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** ProductReview has a manual BIGINT key and V3.6 defines no sequence for it. */
@Component
public final class ReviewIdAllocator {
    private final JdbcTemplate jdbc;
    public ReviewIdAllocator(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public long next() {
        Long next = jdbc.queryForObject("SELECT COALESCE(MAX([id]), CONVERT(BIGINT, 0)) + 1 " +
                "FROM [dbo].[ProductReview] WITH (UPDLOCK, HOLDLOCK)", Long.class);
        if (next == null || next <= 0) throw new IllegalStateException("ProductReview id allocation failed");
        return next;
    }
}
