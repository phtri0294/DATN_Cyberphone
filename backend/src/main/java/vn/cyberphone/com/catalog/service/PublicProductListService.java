package cyberphone.com.catalog.service;


import cyberphone.com.catalog.entity.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * CODE0018 / PUB-R02 candidate. Public-only product listing; no cost, stock, IMEI.
 * Sort identifiers, exact-category matching and priceRange JSON shape require review.
 * Not a Hibernate/SQL Server-tested implementation.
 */
public final class PublicProductListService {
    @FunctionalInterface public interface SnapshotSource { CatalogSnapshot load(); }
    /** CODE0019 opt-in source: bounded ACTIVE product ID-ordered pages, bulk sibling rows.
     * In-memory snapshot remains the fallback for name sorting and old tests.
     * This reduces peak retained Product/SKU/Image rows, NOT SQL query count or
     * database isolation guarantees. SQL Server/Hibernate benchmark NOT_RUN.
     */
    public interface BoundedSnapshotSource extends SnapshotSource {
        List<CategoryRow> loadActiveCategories();
        List<ProductRow> loadActiveProductPage(int zeroBasedPage, int size, boolean descending);
        List<VariantRow> loadActiveVariantsForIds(Collection<Long> productIds);
        List<ImageRow> loadImagesForIds(Collection<Long> productIds);
    }
    public record ProductRow(Long id, Long categoryId, String name, String slug,
                             String brandName, String productType, String status) { }
    public record CategoryRow(Long id, Long parentId, String status) { }
    public record VariantRow(Long id, Long productId, String status, BigDecimal price,
                             BigDecimal salePrice, LocalDateTime saleStartAt, LocalDateTime saleEndAt) { }
    public record ImageRow(Long id, Long productId, Long variantId, String imageUrl,
                           Integer sortOrder, Boolean isPrimary) { }
    public record CatalogSnapshot(List<ProductRow> products, List<CategoryRow> activeCategories,
                                  List<VariantRow> variants, List<ImageRow> images) {
        public CatalogSnapshot {
            products = List.copyOf(products);
            activeCategories = List.copyOf(activeCategories);
            variants = List.copyOf(variants);
            images = List.copyOf(images);
        }
    }
    public record Query(int page, int size, String keyword, Long categoryId, String productType,
                        String brandName, String sort) {
        public Query {
            if (page < 1 || size < 1 || size > 50 || categoryId != null && categoryId <= 0L)
                throw new IllegalArgumentException("pagination or categoryId");
            keyword = normalize(keyword, 100);
            productType = normalize(productType, 20);
            brandName = normalize(brandName, 100);
            sort = sort == null || sort.isBlank() ? "idAsc" : sort;
            if (!Set.of("idAsc", "idDesc", "nameAsc", "nameDesc").contains(sort))
                throw new IllegalArgumentException("invalid sort");
        }
        private static String normalize(String value, int max) {
            if (value == null) return null;
            String s=value.trim();
            if (s.length()>max || s.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("invalid text filter");
            return s.isEmpty() ? null : s;
        }
    }
    public record PriceRange(String min, String max) { }
    public record PublicImage(String imageUrl) { }
    public record Item(String id, String name, String slug, String brandName,
                       String productType, List<PublicImage> images, PriceRange priceRange,
                       boolean available) {
        public Item { images=List.copyOf(images); }
    }
    public record Pagination(int page, int size, long totalItems, int totalPages) { }
    public record PageData(List<Item> items, Pagination pagination) {
        public PageData { items=List.copyOf(items); }
    }

    private final SnapshotSource source;
    private final TrustedPublicImageUrlPolicy trustedImages;
    private final Clock clock;
    public PublicProductListService(SnapshotSource source, TrustedPublicImageUrlPolicy trustedImages, Clock clock) {
        this.source=Objects.requireNonNull(source);
        this.trustedImages=Objects.requireNonNull(trustedImages);
        this.clock=Objects.requireNonNull(clock);
    }
    public PageData list(Query q) {
        Objects.requireNonNull(q);
        if (source instanceof BoundedSnapshotSource bounded
                && ("idAsc".equals(q.sort()) || "idDesc".equals(q.sort()))) {
            return new BoundedPublicProductPager(bounded, trustedImages, clock).list(q);
        }
        CatalogSnapshot snapshot=Objects.requireNonNull(source.load(),"catalog source");
        Map<Long,CategoryRow> cats=new HashMap<>();
        for (CategoryRow c:snapshot.activeCategories()) {
            if(c==null || c.id()==null || c.id()<=0 || !"ACTIVE".equals(c.status())
                    || cats.putIfAbsent(c.id(),c)!=null)
                throw new IllegalStateException("invalid active category snapshot");
        }
        Map<Long,Boolean> visibleCats=new HashMap<>();
        Map<Long,List<VariantRow>> variants=new HashMap<>();
        for (VariantRow v:snapshot.variants()) {
            if(v==null || v.productId()==null || v.productId()<=0 || v.id()==null || v.id()<=0)
                throw new IllegalStateException("invalid SKU relationship");
            if("ACTIVE".equals(v.status())) variants.computeIfAbsent(v.productId(), k->new ArrayList<>()).add(v);
        }
        Map<Long,List<ImageRow>> images=new HashMap<>();
        for (ImageRow im:snapshot.images()) {
            if(im==null || im.productId()==null || im.productId()<=0 || im.id()==null || im.id()<=0) continue;
            images.computeIfAbsent(im.productId(), k->new ArrayList<>()).add(im);
        }
        Instant now=clock.instant();
        List<Item> result=new ArrayList<>();
        Set<Long> seenProducts=new HashSet<>();
        for(ProductRow p:snapshot.products()) {
            if(p==null || p.id()==null || p.id()<=0 || !seenProducts.add(p.id()))
                throw new IllegalStateException("invalid product snapshot");
            if(!"ACTIVE".equals(p.status()) || p.categoryId()==null
                    || !isPublicCategory(p.categoryId(),cats,visibleCats)) continue;
            if(blank(p.name()) || blank(p.slug()) || blank(p.brandName()) || blank(p.productType()))
                throw new IllegalStateException("invalid active product");
            if(q.categoryId()!=null && !q.categoryId().equals(p.categoryId())) continue;
            if(!containsIgnoreCase(p.name(),q.keyword()) && !containsIgnoreCase(p.slug(),q.keyword())) continue;
            if(q.productType()!=null && !p.productType().equalsIgnoreCase(q.productType())) continue;
            if(q.brandName()!=null && !p.brandName().equalsIgnoreCase(q.brandName())) continue;
            List<VariantRow> own=variants.getOrDefault(p.id(),List.of());
            BigDecimal min=null,max=null;
            Set<Long> activeIds=new HashSet<>();
            for (VariantRow v:own) {
                if(!activeIds.add(v.id())) throw new IllegalStateException("duplicate active SKU");
                BigDecimal amount=price(v,now);
                if(min==null || amount.compareTo(min)<0) min=amount;
                if(max==null || amount.compareTo(max)>0) max=amount;
            }
            PriceRange range=min==null?null:new PriceRange(money(min),money(max));
            List<ImageRow> safe=new ArrayList<>();
            for (ImageRow im:images.getOrDefault(p.id(),List.of())) {
                if(im.variantId()!=null && !activeIds.contains(im.variantId())) continue;
                if(im.sortOrder()==null || im.sortOrder()<0 || !trustedImages.isPublic(im.imageUrl())) continue;
                safe.add(im);
            }
            safe.sort(Comparator.comparing((ImageRow x)->Boolean.TRUE.equals(x.isPrimary())).reversed()
                    .thenComparingInt(ImageRow::sortOrder).thenComparingLong(ImageRow::id));
            List<PublicImage> pictures=new ArrayList<>();
            Set<Long> seenImages=new HashSet<>();
            for(ImageRow im:safe) {
                if(!seenImages.add(im.id())) throw new IllegalStateException("duplicate public image");
                pictures.add(new PublicImage(im.imageUrl()));
            }
            result.add(new Item(Long.toString(p.id()),p.name(),p.slug(),p.brandName(),p.productType(),
                    pictures,range,min!=null));
        }
        Comparator<Item> comparator=switch(q.sort()) {
            case "idDesc" -> Comparator.comparingLong((Item x)->Long.parseLong(x.id())).reversed();
            case "nameAsc" -> Comparator.comparing(Item::name,String.CASE_INSENSITIVE_ORDER)
                    .thenComparingLong(x->Long.parseLong(x.id()));
            case "nameDesc" -> Comparator.comparing(Item::name,String.CASE_INSENSITIVE_ORDER).reversed()
                    .thenComparingLong(x->Long.parseLong(x.id()));
            default -> Comparator.comparingLong(x->Long.parseLong(x.id()));
        };
        result.sort(comparator);
        long start=((long)q.page()-1L)*q.size();
        int from=(int)Math.min(start, (long)result.size());
        int to=(int)Math.min(start+q.size(), (long)result.size());
        long count=result.size();
        int totalPages=(int)((count+q.size()-1L)/q.size());
        return new PageData(result.subList(from,to),new Pagination(q.page(),q.size(),count,totalPages));
    }
    private static boolean blank(String x){return x==null || x.isBlank();}
    private static boolean containsIgnoreCase(String target,String key){return key==null || target.toLowerCase(Locale.ROOT).contains(key.toLowerCase(Locale.ROOT));}
    private static boolean isPublicCategory(long id,Map<Long,CategoryRow> categories, Map<Long,Boolean> cache) {
        if(cache.containsKey(id)) return cache.get(id);
        Set<Long> visited=new HashSet<>();
        Long current=id;
        while(current!=null) {
            if(!visited.add(current)) {cache.put(id,false);return false;}
            CategoryRow c=categories.get(current);
            if(c==null){cache.put(id,false);return false;}
            current=c.parentId();
        }
        cache.put(id,true);return true;
    }
    private static BigDecimal price(VariantRow v,Instant now){
        BigDecimal base=v.price();
        if(base==null || base.signum()<0) throw new IllegalStateException("invalid public price");
        BigDecimal sale=v.salePrice();
        if(sale!=null && sale.signum()>=0 && sale.compareTo(base)<=0
                && v.saleStartAt()!=null && v.saleEndAt()!=null
                && !v.saleEndAt().isBefore(v.saleStartAt())) {
            Instant start=v.saleStartAt().toInstant(ZoneOffset.UTC);
            Instant end=v.saleEndAt().toInstant(ZoneOffset.UTC);
            if(!now.isBefore(start)&&!now.isAfter(end))return sale;
        }
        return base;
    }
    private static String money(BigDecimal n){
        try{return n.setScale(2,RoundingMode.UNNECESSARY).toPlainString();}
        catch(ArithmeticException e){throw new IllegalStateException("invalid money scale",e);}
    }
}
