package cyberphone.com.favorite.repository;

import cyberphone.com.favorite.entity.ProductFavorite;
import cyberphone.com.favorite.entity.id.ProductFavoriteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface ProductFavoriteRepository extends JpaRepository<ProductFavorite, ProductFavoriteId> {
    org.springframework.data.domain.Page<ProductFavorite> findAllByUserIdOrderByCreatedAtDescProductIdAsc(
            Long userId, Pageable pageable);
    long deleteByUserIdAndProductId(Long userId, Long productId);

    interface FavoriteCountProjection {
        Long getProductId();
        String getName();
        Long getFavorites();
    }

    @Query("select f.productId as productId, p.name as name, count(f.userId) as favorites " +
            "from ProductFavorite f join f.productIdRef p group by f.productId, p.name " +
            "order by count(f.userId) desc, f.productId asc")
    Page<FavoriteCountProjection> findFavoriteStats(Pageable pageable);
}
