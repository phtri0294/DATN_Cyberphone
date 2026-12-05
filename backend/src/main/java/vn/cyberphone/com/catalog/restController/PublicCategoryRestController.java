package cyberphone.com.catalog.restController;


import cyberphone.com.catalog.service.PublicCategoryService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CODE0015: PUBLIC GET /api/v1/categories, 1-based pagination max size 50.
 * Response status 500 on unavailable repository (never disclose DB details).
 * Real Spring WebMvc/JPA/HTTP runtime NOT_RUN; JDK source tests executed.
 */
@RestController
public final class PublicCategoryRestController {
    public record Meta(String requestId) { }
    public record Success(PublicCategoryService.PageData data, Meta meta) { }
    private final PublicCategoryService categories;
    public PublicCategoryRestController(PublicCategoryService categories) {
        this.categories = Objects.requireNonNull(categories, "category service");
    }

    @GetMapping("/api/v1/categories")
    public ResponseEntity<?> getCategories(
            @RequestParam(value = "page", required = false) String page,
            @RequestParam(value = "size", required = false) String size,
            @RequestParam(value = "parentId", required = false) String parentId) {
        final int parsedPage, parsedSize;
        final Long parsedParent;
        try {
            parsedPage = parsePositiveInt(page, 1);
            parsedSize = parsePositiveInt(size, 20);
            parsedParent = parentId == null ? null : parsePositiveLong(parentId);
        } catch (IllegalArgumentException invalid) {
            return ResponseEntity.status(400).build();
        }
        try {
            return ResponseEntity.ok(new Success(
                    categories.list(parsedPage, parsedSize, parsedParent),
                    new Meta(UUID.randomUUID().toString())));
        } catch (IllegalArgumentException invalid) {
            return ResponseEntity.status(400).build();
        } catch (RuntimeException unavailable) {
            return ResponseEntity.status(500).build();
        }
    }

    private static int parsePositiveInt(String value, int fallback) {
        if (value == null) return fallback;
        if (!value.matches("[0-9]{1,10}")) throw new IllegalArgumentException("invalid int");
        long n = Long.parseLong(value);
        if (n < 1 || n > Integer.MAX_VALUE) throw new IllegalArgumentException("int out of range");
        return (int)n;
    }
    private static long parsePositiveLong(String value) {
        if (!value.matches("[0-9]{1,19}")) throw new IllegalArgumentException("invalid id");
        long n = Long.parseLong(value);
        if (n < 1) throw new IllegalArgumentException("id must be positive");
        return n;
    }
}
