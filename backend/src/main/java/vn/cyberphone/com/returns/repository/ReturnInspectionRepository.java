package cyberphone.com.returns.repository;

import cyberphone.com.returns.entity.ReturnInspection;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ReturnInspectionRepository extends JpaRepository<ReturnInspection, Long> {
    java.util.List<ReturnInspection> findAllByOrderItemIdInAndInspectionSource(
            java.util.Collection<Long> orderItemIds, String inspectionSource);
    java.util.List<ReturnInspection> findAllByReturnRequestIdOrderByOrderItemIdAsc(Long returnRequestId);
    java.util.Optional<ReturnInspection> findByReturnRequestIdAndOrderItemId(Long returnRequestId, Long orderItemId);
}
