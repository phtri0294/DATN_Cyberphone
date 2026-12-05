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

/** CODE0016 S2 PUB-R04 candidate: public-only SKU projection; not transaction/SQL tested. */
public final class PublicVariantService {
    public interface SnapshotSource { Optional<VariantSnapshot> load(long variantId); }
    public record CategoryRow(Long id, Long parentId, String status) { }
    public record AttributeRow(String code, String value) { }
    public record VariantSnapshot(Long id, Long productId, String skuCode,
                                  String variantName, String variantStatus, String productStatus,
                                  Long categoryId, BigDecimal price, BigDecimal salePrice,
                                  LocalDateTime saleStartAt, LocalDateTime saleEndAt,
                                  List<CategoryRow> activeCategories, List<AttributeRow> attributes) {
        public VariantSnapshot {
            activeCategories = List.copyOf(activeCategories);
            attributes = List.copyOf(attributes);
        }
    }
    public record Attribute(String code, String value) { }
    public record PublicVariant(String id, String productId, String skuCode,
                                String variantName, List<Attribute> attributes,
                                String displayPrice, String priceAsOf) {
        public PublicVariant { attributes = List.copyOf(attributes); }
    }
    public static final class NotFound extends RuntimeException { }
    private final SnapshotSource source;
    private final Clock clock;
    public PublicVariantService(SnapshotSource source, Clock clock) {
        this.source = Objects.requireNonNull(source); this.clock = Objects.requireNonNull(clock);
    }
    /** Returns no information for inactive SKU, Product or Category and all ancestors. */
    public PublicVariant get(long id) {
        if (id < 1) throw new IllegalArgumentException("invalid variantId");
        Optional<VariantSnapshot> maybe = Objects.requireNonNull(source.load(id), "snapshot");
        if (maybe.isEmpty()) throw new NotFound();
        VariantSnapshot s = maybe.get();
        if (s.id() == null || s.productId() == null || s.categoryId() == null
                || s.id() <= 0 || s.productId() <= 0 || s.categoryId() <= 0
                || !s.id().equals(id) || !"ACTIVE".equals(s.variantStatus())
                || !"ACTIVE".equals(s.productStatus()) || !publicCategory(s.categoryId(), s.activeCategories()))
            throw new NotFound();
        if (s.skuCode() == null || s.skuCode().isBlank()
                || s.variantName() == null || s.variantName().isBlank()
                || s.price() == null || s.price().signum() < 0)
            throw new IllegalStateException("invalid public variant snapshot");
        Map<String,String> attributes = new TreeMap<>();
        for (AttributeRow a : s.attributes()) {
            if (a == null || a.code() == null || a.code().isBlank() || a.value() == null || a.value().isBlank())
                throw new IllegalStateException("invalid variant attribute");
            if (attributes.putIfAbsent(a.code(),a.value()) != null)
                throw new IllegalStateException("duplicate variant attribute");
        }
        Instant now = clock.instant();
        BigDecimal display = s.price();
        boolean bounded = s.saleStartAt() != null && s.saleEndAt() != null
                && !s.saleEndAt().isBefore(s.saleStartAt());
        if (s.salePrice() != null && s.salePrice().signum() >= 0 && bounded) {
            Instant start = s.saleStartAt().toInstant(ZoneOffset.UTC);
            Instant end = s.saleEndAt().toInstant(ZoneOffset.UTC);
            if (!now.isBefore(start) && !now.isAfter(end) && s.salePrice().compareTo(s.price()) <= 0)
                display = s.salePrice();
        }
        String money;
        try { money = display.setScale(2, RoundingMode.UNNECESSARY).toPlainString(); }
        catch (ArithmeticException invalidMoney) { throw new IllegalStateException("invalid money scale", invalidMoney); }
        List<Attribute> publicAttributes = new ArrayList<>();
        for (var e : attributes.entrySet()) publicAttributes.add(new Attribute(e.getKey(),e.getValue()));
        return new PublicVariant(Long.toString(s.id()),Long.toString(s.productId()),s.skuCode(),
                s.variantName(),publicAttributes,money,now.toString());
    }
    private static boolean publicCategory(long categoryId, List<CategoryRow> rows) {
        Map<Long,CategoryRow> byId = new HashMap<>();
        for (CategoryRow c : rows) {
            if (c == null || c.id() == null || c.id() <= 0 || !"ACTIVE".equals(c.status())
                    || byId.putIfAbsent(c.id(), c) != null)
                throw new IllegalStateException("invalid active category snapshot");
        }
        Set<Long> visited = new HashSet<>();
        Long walk = categoryId;
        while (walk != null) {
            if (!visited.add(walk)) return false;
            CategoryRow c = byId.get(walk);
            if (c == null) return false;
            walk = c.parentId();
        }
        return true;
    }
}
