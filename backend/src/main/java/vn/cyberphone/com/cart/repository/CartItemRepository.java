package cyberphone.com.cart.repository;

import cyberphone.com.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    /** CODE0021: only rows owned by JWT+session-verified subject, never client userId. */
    java.util.List<CartItem> findAllByUserIdOrderByIdAsc(Long userId);
    Page<CartItem> findByUserId(Long userId, Pageable pageable);

    /** RC-09: DB enforces UQ(user_id,variant_id); call under user row lock. */
    java.util.Optional<CartItem> findByUserIdAndVariantId(Long userId, Long variantId);

    /** RC-10 candidate: owner-scoped derived delete; @Transactional at adapter boundary. */
    long deleteByUserIdAndVariantId(Long userId, Long variantId);
}
