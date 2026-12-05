package cyberphone.com.favorite.service.impl;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.favorite.entity.ProductFavorite;
import cyberphone.com.favorite.entity.id.ProductFavoriteId;
import cyberphone.com.favorite.repository.ProductFavoriteRepository;
import cyberphone.com.favorite.service.FavoriteService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FavoriteServiceImpl implements FavoriteService {
    private final ProductFavoriteRepository favorites;
    private final EntityManager em;
    private final boolean enabled;

    public FavoriteServiceImpl(ProductFavoriteRepository favorites, EntityManager em,
            @Value("${cyberphone.sprint5.community-writes-enabled:false}") boolean enabled) {
        this.favorites = favorites;
        this.em = em;
        this.enabled = enabled;
    }

    @Override
    @Transactional(readOnly = true)
    public Page list(long actor, int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var result = favorites.findAllByUserIdOrderByCreatedAtDescProductIdAsc(actor,
                PageRequest.of(page, size, Sort.unsorted()));
        return new Page(result.getContent().stream().map(f -> new Favorite(
                Long.toString(f.getProductId()), f.getProductIdRef().getName(),
                f.getProductIdRef().getSlug(), f.getCreatedAt())).toList(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional
    public void add(long actor, long productId) {
        requireEnabled();
        if (actor <= 0 || productId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Product product = em.find(Product.class, productId, LockModeType.PESSIMISTIC_WRITE);
        if (product == null || !"ACTIVE".equals(product.getStatus()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        ProductFavoriteId key = new ProductFavoriteId();
        key.setUserId(actor);
        key.setProductId(productId);
        if (favorites.existsById(key)) return;
        favorites.saveAndFlush(ProductFavorite.create(actor, productId, LocalDateTime.now()));
    }

    @Override
    @Transactional
    public void remove(long actor, long productId) {
        requireEnabled();
        if (actor <= 0 || productId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        favorites.deleteByUserIdAndProductId(actor, productId);
    }

    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Favorite writes are disabled pending Sprint 5 review");
    }
}
