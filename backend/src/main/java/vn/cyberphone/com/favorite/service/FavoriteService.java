package cyberphone.com.favorite.service;

import java.time.LocalDateTime;
import java.util.List;

public interface FavoriteService {
    record Favorite(String productId, String name, String slug, LocalDateTime createdAt) {}

    record Page(List<Favorite> items, int page, int size, long totalElements, int totalPages) {}

    Page list(long actor, int page, int size);

    void add(long actor, long productId);

    void remove(long actor, long productId);
}
