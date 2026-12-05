package cyberphone.com.catalog.service;


import cyberphone.com.catalog.entity.Category;
import cyberphone.com.catalog.entity.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/** Candidate S2 PUB-R03: only public Product/Category/Variant/Image projection. */
public final class PublicProductDetailService {
    @FunctionalInterface public interface SnapshotSource { Optional<ProductSnapshot> load(long id); }
    public record CategoryRow(Long id, Long parentId, String name, String slug, String status) { }
    public record VariantRow(Long id, Long productId, String skuCode, String variantName,
                             String status, BigDecimal price, BigDecimal salePrice,
                             LocalDateTime saleStartAt, LocalDateTime saleEndAt) { }
    public record ImageRow(Long id, Long productId, Long variantId, String imageUrl,
                           String altText, Integer sortOrder, Boolean isPrimary) { }
    public record ProductSnapshot(Long id, Long categoryId, String name, String slug,
                                  String brandName, String productType, String status,
                                  List<CategoryRow> activeCategories, List<VariantRow> variants,
                                  List<ImageRow> images) {
        public ProductSnapshot {
            activeCategories = List.copyOf(activeCategories);
            variants = List.copyOf(variants);
            images = List.copyOf(images);
        }
    }
    public record CategoryInfo(String id, String name, String slug) { }
    public record PublicVariant(String id, String skuCode, String variantName,
                                String displayPrice, String priceAsOf) { }
    public record PublicImage(String id, String variantId, String imageUrl,
                              String altText, int sortOrder, boolean isPrimary) { }
    public record ProductDetail(String id, String name, String slug, String brandName,
                                String productType, CategoryInfo category,
                                List<PublicVariant> variants, List<PublicImage> images) {
        public ProductDetail {
            variants = List.copyOf(variants);
            images = List.copyOf(images);
        }
    }
    public static final class NotFound extends RuntimeException { }
    private final SnapshotSource source;
    private final TrustedPublicImageUrlPolicy trustedImages;
    private final Clock clock;
    public PublicProductDetailService(SnapshotSource source, TrustedPublicImageUrlPolicy trustedImages, Clock clock) {
        this.source=Objects.requireNonNull(source);
        this.trustedImages=Objects.requireNonNull(trustedImages);
        this.clock=Objects.requireNonNull(clock);
    }
    public ProductDetail get(long productId) {
        if (productId < 1) throw new IllegalArgumentException("invalid productId");
        ProductSnapshot p = Objects.requireNonNull(source.load(productId), "snapshot").orElseThrow(NotFound::new);
        if (p.id() == null || !p.id().equals(productId) || p.categoryId()==null
                || p.categoryId()<=0 || !"ACTIVE".equals(p.status())) throw new NotFound();
        if (blank(p.name()) || blank(p.slug()) || blank(p.brandName()) || blank(p.productType()))
            throw new IllegalStateException("invalid public product");
        Map<Long,CategoryRow> categories=new HashMap<>();
        for (CategoryRow row: p.activeCategories()) {
            if (row==null || row.id()==null || row.id()<1 || !"ACTIVE".equals(row.status())
                    || blank(row.name()) || blank(row.slug()) || categories.putIfAbsent(row.id(),row)!=null)
                throw new IllegalStateException("invalid category snapshot");
        }
        Set<Long> visited=new HashSet<>();
        Long walk=p.categoryId();
        while (walk != null) {
            if (!visited.add(walk)) throw new NotFound();
            CategoryRow c=categories.get(walk);
            if (c==null) throw new NotFound();
            walk=c.parentId();
        }
        CategoryRow category=categories.get(p.categoryId());
        Instant now=clock.instant();
        List<PublicVariant> variants=new ArrayList<>();
        Set<Long> activeVariantIds=new HashSet<>();
        for (VariantRow row:p.variants()) {
            if (row==null || row.id()==null || row.id()<1 || row.productId()==null
                    || !row.productId().equals(productId))
                throw new IllegalStateException("invalid variant relationship");
            if (!"ACTIVE".equals(row.status())) continue;
            if (!activeVariantIds.add(row.id()) || blank(row.skuCode()) || blank(row.variantName()))
                throw new IllegalStateException("duplicate or invalid public variant");
            String money=displayPrice(row,now);
            variants.add(new PublicVariant(Long.toString(row.id()),row.skuCode(),row.variantName(),money,now.toString()));
        }
        variants.sort(Comparator.comparingLong(v->Long.parseLong(v.id())));
        List<PublicImage> images=new ArrayList<>();
        Set<Long> seenImageIds=new HashSet<>();
        for (ImageRow row:p.images()) {
            if (row==null || row.id()==null || row.id()<1 || row.productId()==null
                    || !row.productId().equals(productId) || row.sortOrder()==null || row.sortOrder()<0) continue;
            if (row.variantId()!=null && !activeVariantIds.contains(row.variantId())) continue;
            if (!trustedImages.isPublic(row.imageUrl())) continue;
            if (!seenImageIds.add(row.id())) throw new IllegalStateException("duplicate public image");
            images.add(new PublicImage(Long.toString(row.id()),row.variantId()==null?null:Long.toString(row.variantId()),
                    row.imageUrl(),row.altText(),row.sortOrder(),Boolean.TRUE.equals(row.isPrimary())));
        }
        images.sort(Comparator.comparing(PublicImage::isPrimary).reversed()
                .thenComparingInt(PublicImage::sortOrder).thenComparingLong(i->Long.parseLong(i.id())));
        return new ProductDetail(Long.toString(p.id()),p.name(),p.slug(),p.brandName(),p.productType(),
                new CategoryInfo(Long.toString(category.id()),category.name(),category.slug()),variants,images);
    }
    private static boolean blank(String s) { return s==null || s.isBlank(); }
    private static String displayPrice(VariantRow row, Instant now) {
        if (row.price()==null || row.price().signum()<0) throw new IllegalStateException("invalid public price");
        BigDecimal amount=row.price();
        if (row.salePrice()!=null && row.salePrice().signum()>=0
                && row.salePrice().compareTo(row.price())<=0
                && row.saleStartAt()!=null && row.saleEndAt()!=null
                && !row.saleEndAt().isBefore(row.saleStartAt())) {
            Instant start=row.saleStartAt().toInstant(ZoneOffset.UTC);
            Instant end=row.saleEndAt().toInstant(ZoneOffset.UTC);
            if (!now.isBefore(start) && !now.isAfter(end)) amount=row.salePrice();
        }
        try { return amount.setScale(2,RoundingMode.UNNECESSARY).toPlainString(); }
        catch (ArithmeticException invalid) { throw new IllegalStateException("invalid money scale",invalid); }
    }
}
