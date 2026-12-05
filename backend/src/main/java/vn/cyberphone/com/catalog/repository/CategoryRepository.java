package cyberphone.com.catalog.repository;

import cyberphone.com.catalog.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Page<Category> findByStatus(String status, Pageable pageable);

    /** CODE0015 — retrieve ACTIVE rows for in-memory ancestor visibility filtering. */
    List<Category> findAllByStatus(String status);
}
