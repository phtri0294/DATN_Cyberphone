package cyberphone.com.favorite.service;

import cyberphone.com.favorite.repository.ProductFavoriteRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FavoriteStatsService {
    public record Item(long productId, String name, long favorites) {}
    public record Page(List<Item> items, int page, int size, long totalElements, int totalPages) {}

    private final ProductFavoriteRepository favorites;

    public FavoriteStatsService(ProductFavoriteRepository favorites) {
        this.favorites = favorites;
    }

    @Transactional(readOnly = true)
    public Page list(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var result = favorites.findFavoriteStats(PageRequest.of(page, size, Sort.unsorted()));
        return new Page(result.getContent().stream().map(row -> {
            if (row.getProductId() == null || row.getName() == null || row.getFavorites() == null)
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Favorite statistics returned an invalid product row");
            return new Item(row.getProductId(), row.getName(), row.getFavorites());
        }).toList(), result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
