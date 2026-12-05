package cyberphone.com.review.service;

import java.time.LocalDateTime;
import java.util.List;

public interface ReviewService {
    record Submit(long orderItemId, Integer rating, String comment) {}

    record Review(String id, String productId, String productName, Integer rating, String comment, String status,
            LocalDateTime createdAt, LocalDateTime updatedAt) {}

    record Page(List<Review> items, int page, int size, long totalElements, int totalPages) {}

    Review create(long actor, Submit input);

    Review update(long actor, long reviewId, Submit input);

    Page publicForProduct(long productId, int page, int size);

    Page moderationQueue(int page, int size);

    Review moderate(long actor, long reviewId, boolean approve);
}
