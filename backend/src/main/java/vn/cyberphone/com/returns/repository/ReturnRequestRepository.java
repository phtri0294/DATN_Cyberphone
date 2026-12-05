package cyberphone.com.returns.repository;

import cyberphone.com.returns.entity.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    Page<ReturnRequest> findAllByOrderByRequestedAtDescIdDesc(Pageable pageable);
    java.util.Optional<ReturnRequest> findByOrderIdAndStatusIn(Long orderId, java.util.Collection<String> statuses);
}
