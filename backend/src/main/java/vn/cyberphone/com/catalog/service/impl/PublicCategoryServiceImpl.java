package cyberphone.com.catalog.service.impl;

import cyberphone.com.catalog.entity.Category;
import cyberphone.com.catalog.repository.CategoryRepository;
import cyberphone.com.catalog.service.PublicCategoryService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicCategoryServiceImpl implements PublicCategoryService {
    private record CategoryRow(Long id, Long parentId, String name, String slug, String status) { }

    private final CategoryRepository categories;

    public PublicCategoryServiceImpl(CategoryRepository categories) {
        this.categories = Objects.requireNonNull(categories, "category repository");
    }

    @Override
    @Transactional(readOnly = true)
    public PageData list(int page, int size, Long parentId) {
        if (page < 1 || size < 1 || size > 50 || (parentId != null && parentId <= 0)) {
            throw new IllegalArgumentException("invalid pagination or parentId");
        }

        List<Category> entities = Objects.requireNonNull(
                categories.findAllByStatus("ACTIVE"), "active categories");
        List<CategoryRow> rows = new ArrayList<>(entities.size());
        for (Category category : entities) {
            if (category == null) throw new IllegalStateException("null category from repository");
            rows.add(new CategoryRow(category.getId(), category.getParentId(), category.getName(),
                    category.getSlug(), category.getStatus()));
        }

        Map<Long, CategoryRow> byId = new HashMap<>();
        for (CategoryRow row : rows) {
            if (row.id() == null || row.id() <= 0 || row.name() == null || row.name().isBlank()
                    || row.slug() == null || row.slug().isBlank() || !"ACTIVE".equals(row.status())) {
                throw new IllegalStateException("invalid active catalog snapshot");
            }
            if (byId.putIfAbsent(row.id(), row) != null) {
                throw new IllegalStateException("duplicate category id");
            }
        }

        if (parentId != null && !isPublic(parentId, byId)) {
            return new PageData(List.of(), new Pagination(page, size, 0, 0));
        }
        List<Item> visible = new ArrayList<>();
        for (CategoryRow row : rows) {
            if (parentId != null && !parentId.equals(row.parentId())) continue;
            if (!isPublic(row.id(), byId)) continue;
            visible.add(new Item(Long.toString(row.id()),
                    row.parentId() == null ? null : Long.toString(row.parentId()), row.name(), row.slug()));
        }
        visible.sort(Comparator.comparingLong(item -> Long.parseLong(item.id())));
        long start = ((long) page - 1L) * size;
        int from = (int) Math.min(start, visible.size());
        int to = (int) Math.min(start + size, visible.size());
        long count = visible.size();
        int pages = (int) ((count + size - 1L) / size);
        return new PageData(visible.subList(from, to), new Pagination(page, size, count, pages));
    }

    private static boolean isPublic(Long id, Map<Long, CategoryRow> byId) {
        Set<Long> visited = new HashSet<>();
        Long currentId = id;
        while (currentId != null) {
            if (!visited.add(currentId)) return false;
            CategoryRow current = byId.get(currentId);
            if (current == null || !"ACTIVE".equals(current.status())) return false;
            currentId = current.parentId();
        }
        return true;
    }
}
