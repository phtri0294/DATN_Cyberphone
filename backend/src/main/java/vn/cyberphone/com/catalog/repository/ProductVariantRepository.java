package cyberphone.com.catalog.repository;

import cyberphone.com.catalog.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    Page<ProductVariant> findByProductId(Long productId, Pageable pageable);
    /** CODE0017 catalog detail: all variants, then service filters INACTIVE. */
    java.util.List<ProductVariant> findAllByProductId(Long productId);
    /** CODE0018 bulk public catalog source; runtime SQL / performance NOT_RUN. */
    java.util.List<ProductVariant> findAllByStatus(String status);
    /** CODE0019 batch-load active variants for up to 50 product IDs. */
    java.util.List<ProductVariant> findAllByProductIdInAndStatus(java.util.Collection<Long> productIds, String status);
}
