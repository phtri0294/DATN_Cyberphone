package cyberphone.com.catalog.repository.adapter;


import cyberphone.com.catalog.entity.Category;
import cyberphone.com.catalog.repository.CategoryRepository;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import cyberphone.com.catalog.service.PublicVariantService;
import cyberphone.com.catalog.entity.VariantAttribute;
import cyberphone.com.catalog.repository.VariantAttributeRepository;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
/** CODE0016 adapter: only JPA repository calls; no native SQL; SQL isolation unverified. */
public class JpaPublicVariantSource implements PublicVariantService.SnapshotSource {
    private final ProductVariantRepository variants;
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final VariantAttributeRepository attributes;
    public JpaPublicVariantSource(ProductVariantRepository variants, ProductRepository products,
                                  CategoryRepository categories, VariantAttributeRepository attributes) {
        this.variants=Objects.requireNonNull(variants); this.products=Objects.requireNonNull(products);
        this.categories=Objects.requireNonNull(categories);this.attributes=Objects.requireNonNull(attributes);
    }
    @Override @Transactional(readOnly=true)
    public Optional<PublicVariantService.VariantSnapshot> load(long variantId) {
        Optional<ProductVariant> found=variants.findById(variantId);
        if (found.isEmpty()) return Optional.empty();
        ProductVariant v=found.get();
        if (v.getId()==null || !"ACTIVE".equals(v.getStatus())) return Optional.empty();
        Product p=products.findById(v.getProductId()).orElse(null);
        if (p==null || !"ACTIVE".equals(p.getStatus())) return Optional.empty();
        List<PublicVariantService.CategoryRow> cs=new ArrayList<>();
        for (Category c: categories.findAllByStatus("ACTIVE"))
            cs.add(new PublicVariantService.CategoryRow(c.getId(),c.getParentId(),c.getStatus()));
        // A hidden category is rejected by the domain service before any public response.
        List<PublicVariantService.AttributeRow> as=new ArrayList<>();
        for (VariantAttribute a: attributes.findAllByVariantId(variantId))
            as.add(new PublicVariantService.AttributeRow(a.getAttributeCode(),a.getAttributeValue()));
        return Optional.of(new PublicVariantService.VariantSnapshot(v.getId(),v.getProductId(),
                v.getSkuCode(),v.getVariantName(),v.getStatus(),p.getStatus(),p.getCategoryId(),
                v.getPrice(),v.getSalePrice(),v.getSaleStartAt(),v.getSaleEndAt(),cs,as));
    }
}
