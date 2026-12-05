package cyberphone.com.account.repository;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;
import java.util.UUID;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface AuthSessionRepository extends JpaRepository<AuthSession, Long> {
    Optional<AuthSession> findBySessionPublicId(UUID sessionPublicId);
    java.util.List<AuthSession> findAllByUserId(Long userId);

    /**
     * CODE0011 candidate: request session with its linked AppUser fetched in
     * the same ORM query plan. The real SQL and transaction semantics MUST be
     * verified against Hibernate + SQL Server V3.6 TEST before deployment.
     * Never replace this with two lazy SELECTs without concurrency review.
     */
    @EntityGraph(attributePaths = {"userIdRef"}, type = EntityGraph.EntityGraphType.FETCH)
    Optional<AuthSession> findForGuardBySessionPublicId(UUID sessionPublicId);
}
