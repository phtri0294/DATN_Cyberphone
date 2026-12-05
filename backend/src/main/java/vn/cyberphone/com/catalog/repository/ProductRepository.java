package cyberphone.com.catalog.repository;

import cyberphone.com.catalog.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {
    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);
    /** CODE0018 bulk public catalog source; runtime SQL / performance NOT_RUN. */
    java.util.List<Product> findAllByStatus(String status);
    /** CODE0019 bounded-page source; deterministic ID ORDER BY via Pageable. */
    java.util.List<Product> findAllByStatus(String status, Pageable pageable);
}
