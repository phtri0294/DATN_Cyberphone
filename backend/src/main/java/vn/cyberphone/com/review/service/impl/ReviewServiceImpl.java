package cyberphone.com.review.service.impl;

import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.common.service.ReviewIdAllocator;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.repository.OrderItemRepository;
import cyberphone.com.review.entity.ProductReview;
import cyberphone.com.review.repository.ProductReviewRepository;
import cyberphone.com.review.service.ReviewService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReviewServiceImpl implements ReviewService {
    private final ProductReviewRepository reviews;
    private final OrderItemRepository orderItems;
    private final EntityManager em;
    private final ReviewIdAllocator ids;
    private final boolean enabled;

    public ReviewServiceImpl(ProductReviewRepository reviews, OrderItemRepository orderItems,
            EntityManager em, ReviewIdAllocator ids,
            @Value("${cyberphone.sprint5.community-writes-enabled:false}") boolean enabled) {
        this.reviews = reviews;
        this.orderItems = orderItems;
        this.em = em;
        this.ids = ids;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public Review create(long actor, Submit input) {
        requireEnabled();
        if (actor <= 0 || input == null || input.orderItemId() <= 0) invalid();
        validate(input.rating(), input.comment());
        OrderItem line = orderItems.findReviewEligibleItem(input.orderItemId(), actor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
        if (variant == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        long productId = variant.getProductId();
        if (reviews.findByUserIdAndProductId(actor, productId).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Review already exists for this product");
        LocalDateTime now = LocalDateTime.now();
        ProductReview review = ProductReview.create(ids.next(), actor, productId, line.getId(),
                input.rating(), normalize(input.comment()), now);
        try {
            reviews.saveAndFlush(review);
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Review already exists for this product");
        }
        return view(review);
    }

    @Override
    @Transactional
    public Review update(long actor, long reviewId, Submit input) {
        requireEnabled();
        if (actor <= 0 || reviewId <= 0 || input == null) invalid();
        validate(input.rating(), input.comment());
        ProductReview review = em.find(ProductReview.class, reviewId, LockModeType.PESSIMISTIC_WRITE);
        if (review == null || review.getUserId() != actor)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        OrderItem line = orderItems.findReviewEligibleItem(input.orderItemId(), actor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
        if (variant == null || !review.getProductId().equals(variant.getProductId())) invalid();
        review.setOrderItemId(line.getId());
        review.setRating(input.rating());
        review.setComment(normalize(input.comment()));
        review.setStatus("PENDING");
        review.setModeratedBy(null);
        review.setModeratedAt(null);
        review.setUpdatedAt(LocalDateTime.now());
        reviews.saveAndFlush(review);
        return view(review);
    }

    @Override
    @Transactional(readOnly = true)
    public Page publicForProduct(long productId, int page, int size) {
        validatePage(productId, page, size);
        var result = reviews.findAllByProductIdAndStatusOrderByCreatedAtDescIdDesc(productId,
                "APPROVED", PageRequest.of(page, size, Sort.unsorted()));
        return page(result);
    }

    @Override
    @Transactional(readOnly = true)
    public Page moderationQueue(int page, int size) {
        validatePage(1, page, size);
        return page(reviews.findAllByStatusOrderByCreatedAtAscIdAsc("PENDING",
                PageRequest.of(page, size, Sort.unsorted())));
    }

    @Override
    @Transactional
    public Review moderate(long actor, long reviewId, boolean approve) {
        requireEnabled();
        if (actor <= 0 || reviewId <= 0) invalid();
        ProductReview review = em.find(ProductReview.class, reviewId, LockModeType.PESSIMISTIC_WRITE);
        if (review == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"PENDING".equals(review.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending reviews can be moderated");
        review.setStatus(approve ? "APPROVED" : "REJECTED");
        review.setModeratedBy(actor);
        review.setModeratedAt(LocalDateTime.now());
        review.setUpdatedAt(review.getModeratedAt());
        reviews.saveAndFlush(review);
        return view(review);
    }

    private static Page page(org.springframework.data.domain.Page<ProductReview> result) {
        return new Page(result.getContent().stream().map(ReviewServiceImpl::view).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private static Review view(ProductReview review) {
        return new Review(Long.toString(review.getId()), Long.toString(review.getProductId()),
                review.getProductIdRef().getName(), review.getRating(), review.getComment(), review.getStatus(),
                review.getCreatedAt(), review.getUpdatedAt());
    }

    private static void validate(Integer rating, String comment) {
        if (rating == null || rating < 1 || rating > 5 || (comment != null && (comment.length() > 2000
                || comment.chars().anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\t')))) invalid();
    }

    private static String normalize(String comment) {
        if (comment == null || comment.isBlank()) return null;
        String value = comment.strip();
        return value.isEmpty() ? null : value;
    }

    private static void validatePage(long id, int page, int size) {
        if (id < 1 || page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Review writes are disabled pending Sprint 5 review");
    }

    private static void invalid() { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
}
