package cyberphone.com.account.repository;

import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.entity.id.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
    Page<UserRole> findByUserId(Long userId, Pageable pageable);
    void deleteByUserId(Long userId);
    java.util.List<UserRole> findAllByRoleId(Long roleId);

    /** CODE0012 candidate; real EntityGraph SQL / DB concurrency NOT_RUN. */
    @EntityGraph(attributePaths = {"roleIdRef"}, type = EntityGraph.EntityGraphType.FETCH)
    List<UserRole> findAllByUserId(Long userId);
}
