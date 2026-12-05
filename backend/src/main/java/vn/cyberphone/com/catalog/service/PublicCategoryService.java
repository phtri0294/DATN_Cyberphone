package cyberphone.com.catalog.service;

import java.util.List;

public interface PublicCategoryService {
    record Item(String id, String parentId, String name, String slug) { }
    record Pagination(int page, int size, long totalItems, int totalPages) { }
    record PageData(List<Item> items, Pagination pagination) {
        public PageData {
            items = List.copyOf(items);
        }
    }

    PageData list(int page, int size, Long parentId);
}
