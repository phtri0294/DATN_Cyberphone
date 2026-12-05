package cyberphone.com.review.repository;

import cyberphone.com.review.entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    java.util.Optional<ProductReview> findByUserIdAndProductId(Long userId, Long productId);
    org.springframework.data.domain.Page<ProductReview> findAllByStatusOrderByCreatedAtAscIdAsc(
            String status, Pageable pageable);
    org.springframework.data.domain.Page<ProductReview> findAllByProductIdAndStatusOrderByCreatedAtDescIdDesc(
            Long productId, String status, Pageable pageable);
}
