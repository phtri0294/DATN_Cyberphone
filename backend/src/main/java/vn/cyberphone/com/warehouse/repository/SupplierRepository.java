package cyberphone.com.warehouse.repository;

import cyberphone.com.warehouse.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    boolean existsBySupplierCode(String supplierCode);
}
