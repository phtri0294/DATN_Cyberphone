package cyberphone.com.catalog.repository.adapter;


import cyberphone.com.catalog.entity.Category;
import cyberphone.com.catalog.repository.CategoryRepository;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductImage;
import cyberphone.com.catalog.repository.ProductImageRepository;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import cyberphone.com.catalog.service.PublicProductDetailService;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
/** Candidate adapter; Hibernate fetch plan, DB consistency and production N+1 NOT_RUN. */
public class JpaPublicProductDetailSource implements PublicProductDetailService.SnapshotSource {
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final CategoryRepository categories;
    private final ProductImageRepository images;
    public JpaPublicProductDetailSource(ProductRepository products, ProductVariantRepository variants,
                                        CategoryRepository categories, ProductImageRepository images) {
        this.products=Objects.requireNonNull(products);
        this.variants=Objects.requireNonNull(variants);
        this.categories=Objects.requireNonNull(categories);
        this.images=Objects.requireNonNull(images);
    }
    @Override @Transactional(readOnly=true)
    public Optional<PublicProductDetailService.ProductSnapshot> load(long id) {
        Product p=products.findById(id).orElse(null);
        if (p==null || !"ACTIVE".equals(p.getStatus())) return Optional.empty();
        List<PublicProductDetailService.CategoryRow> cs=new ArrayList<>();
        for (Category c:categories.findAllByStatus("ACTIVE"))
            cs.add(new PublicProductDetailService.CategoryRow(c.getId(),c.getParentId(),c.getName(),c.getSlug(),c.getStatus()));
        List<PublicProductDetailService.VariantRow> vs=new ArrayList<>();
        for (ProductVariant v:variants.findAllByProductId(id))
            vs.add(new PublicProductDetailService.VariantRow(v.getId(),v.getProductId(),v.getSkuCode(),
                    v.getVariantName(),v.getStatus(),v.getPrice(),v.getSalePrice(),v.getSaleStartAt(),v.getSaleEndAt()));
        List<PublicProductDetailService.ImageRow> is=new ArrayList<>();
        for (ProductImage im:images.findAllByProductId(id))
            is.add(new PublicProductDetailService.ImageRow(im.getId(),im.getProductId(),im.getVariantId(),
                    im.getImageUrl(),im.getAltText(),im.getSortOrder(),im.getIsPrimary()));
        return Optional.of(new PublicProductDetailService.ProductSnapshot(p.getId(),p.getCategoryId(),
                p.getName(),p.getSlug(),p.getBrandName(),p.getProductType(),p.getStatus(),cs,vs,is));
    }
}
