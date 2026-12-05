package cyberphone.com.discount.repository;

import cyberphone.com.discount.entity.Discount;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface DiscountRepository extends JpaRepository<Discount, Long> {
    /** CODE0035: locate by natural code; lock + recheck in JpaCheckoutQuoteSource. */
    java.util.Optional<Discount> findByCode(String code);
}
