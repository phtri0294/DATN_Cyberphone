package cyberphone.com.catalog.repository;

import cyberphone.com.catalog.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    Page<ProductImage> findByProductId(Long productId, Pageable pageable);
    /** CODE0017 catalog detail: scope and trusted URL validated before response. */
    java.util.List<ProductImage> findAllByProductId(Long productId);
    /** CODE0019 batch-load product images scoped to a bounded product page. */
    java.util.List<ProductImage> findAllByProductIdIn(java.util.Collection<Long> productIds);
}
