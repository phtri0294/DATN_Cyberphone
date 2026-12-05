package cyberphone.com.catalog.service;

import java.time.Clock;
import java.util.*;

/**
 * CODE0019 opt-in bounded-memory PUBLIC catalog reader.
 * Only idAsc/idDesc are supported: DB and the trusted in-Java filter must
 * preserve the SAME strict order across batches, or we fail closed.
 *
 * An OFFSET-based database scan is not an MVCC snapshot; concurrent writes
 * can cause missing/duplicated rows. No SQL Server TEST execution performed.
 */
public final class BoundedPublicProductPager {
    public static final int BATCH_SIZE = 50;
    private final PublicProductListService.BoundedSnapshotSource source;
    private final TrustedPublicImageUrlPolicy images;
    private final Clock clock;

    public BoundedPublicProductPager(PublicProductListService.BoundedSnapshotSource source,
                                    TrustedPublicImageUrlPolicy images, Clock clock) {
        this.source = Objects.requireNonNull(source);
        this.images = Objects.requireNonNull(images);
        this.clock = Objects.requireNonNull(clock);
    }

    public PublicProductListService.PageData list(PublicProductListService.Query query) {
        Objects.requireNonNull(query);
        if (!Set.of("idAsc", "idDesc").contains(query.sort()))
            throw new IllegalArgumentException("bounded scan requires ID order");
        final boolean desc = "idDesc".equals(query.sort());
        final List<PublicProductListService.CategoryRow> categories =
                List.copyOf(Objects.requireNonNull(source.loadActiveCategories(), "active categories"));
        long start = ((long) query.page() - 1L) * query.size();
        long end = start + query.size();
        long accepted = 0;
        long previousId = desc ? Long.MAX_VALUE : Long.MIN_VALUE;
        List<PublicProductListService.Item> selected = new ArrayList<>(query.size());
        for (int page = 0; ; page++) {
            List<PublicProductListService.ProductRow> batch = List.copyOf(
                    Objects.requireNonNull(source.loadActiveProductPage(page, BATCH_SIZE, desc), "product page"));
            if (batch.isEmpty()) break;
            if (batch.size() > BATCH_SIZE)
                throw new IllegalStateException("bounded source returned oversized page");
            List<Long> ids = new ArrayList<>(batch.size());
            for (PublicProductListService.ProductRow product : batch) {
                if (product == null || product.id() == null || product.id() <= 0
                        || !"ACTIVE".equals(product.status())
                        || desc && product.id() >= previousId
                        || !desc && product.id() <= previousId)
                    throw new IllegalStateException("non-monotonic or non-active product source");
                previousId = product.id();
                ids.add(product.id());
            }
            List<PublicProductListService.VariantRow> variants = List.copyOf(
                    Objects.requireNonNull(source.loadActiveVariantsForIds(ids), "active variants"));
            List<PublicProductListService.ImageRow> rawImages = List.copyOf(
                    Objects.requireNonNull(source.loadImagesForIds(ids), "product images"));
            Set<Long> idSet = new HashSet<>(ids);
            for (PublicProductListService.VariantRow variant : variants)
                if (variant == null || !idSet.contains(variant.productId()) || !"ACTIVE".equals(variant.status()))
                    throw new IllegalStateException("unscoped variant batch");
            for (PublicProductListService.ImageRow image : rawImages)
                if (image == null || !idSet.contains(image.productId()))
                    throw new IllegalStateException("unscoped image batch");

            var chunk = new PublicProductListService.CatalogSnapshot(batch, categories, variants, rawImages);
            var filtered = new PublicProductListService(() -> chunk, images, clock).list(
                    new PublicProductListService.Query(1, BATCH_SIZE, query.keyword(), query.categoryId(),
                            query.productType(), query.brandName(), query.sort()));
            for (PublicProductListService.Item item : filtered.items()) {
                if (accepted >= start && accepted < end) selected.add(item);
                accepted++;
            }
            if (batch.size() < BATCH_SIZE) break;
            // Integer page overflows mean a result cannot be represented correctly.
            if (page == Integer.MAX_VALUE - 1)
                throw new IllegalStateException("too many database pages");
        }
        long pages = (accepted + query.size() - 1) / query.size();
        if (pages > Integer.MAX_VALUE)
            throw new IllegalStateException("pagination count too large");
        return new PublicProductListService.PageData(selected,
                new PublicProductListService.Pagination(query.page(), query.size(), accepted, (int) pages));
    }
}
