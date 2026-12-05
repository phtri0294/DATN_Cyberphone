package cyberphone.com.account.repository;

import cyberphone.com.account.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    /** CODE0036: resolve online checkout profile only for trusted JWT userId. */
    java.util.Optional<Customer> findByUserId(Long userId);

    /** Bounded staff lookup by display-name prefix; never searches private contact fields. */
    Slice<CustomerSearchProjection> findByFullNameStartingWithIgnoreCaseOrderByFullNameAscIdAsc(
            String prefix, Pageable pageable);
}
