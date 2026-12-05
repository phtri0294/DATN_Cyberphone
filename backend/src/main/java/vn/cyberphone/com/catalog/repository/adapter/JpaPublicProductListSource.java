package cyberphone.com.catalog.repository.adapter;


import cyberphone.com.catalog.service.BoundedPublicProductPager;
import cyberphone.com.catalog.entity.Category;
import cyberphone.com.catalog.repository.CategoryRepository;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductImage;
import cyberphone.com.catalog.repository.ProductImageRepository;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import cyberphone.com.catalog.service.PublicProductListService;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
/** Read-only candidate; bulk loads are NOT a production scalability guarantee. */
public class JpaPublicProductListSource implements PublicProductListService.BoundedSnapshotSource {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ProductVariantRepository variants;
    private final ProductImageRepository images;
    public JpaPublicProductListSource(ProductRepository products,CategoryRepository categories,
            ProductVariantRepository variants,ProductImageRepository images){
        this.products=Objects.requireNonNull(products);this.categories=Objects.requireNonNull(categories);
        this.variants=Objects.requireNonNull(variants);this.images=Objects.requireNonNull(images);
    }
    @Override @Transactional(readOnly=true)
    public List<PublicProductListService.CategoryRow> loadActiveCategories() {
        List<PublicProductListService.CategoryRow> rows = new ArrayList<>();
        for (Category c : Objects.requireNonNull(categories.findAllByStatus("ACTIVE")))
            rows.add(new PublicProductListService.CategoryRow(c.getId(), c.getParentId(), c.getStatus()));
        return rows;
    }
    @Override @Transactional(readOnly=true)
    public List<PublicProductListService.ProductRow> loadActiveProductPage(int zeroBasedPage,
                                                                           int batchSize, boolean descending) {
        if (zeroBasedPage < 0 || batchSize < 1 || batchSize > BoundedPublicProductPager.BATCH_SIZE)
            throw new IllegalArgumentException("invalid database page");
        Sort order = Sort.by(descending ? Sort.Direction.DESC : Sort.Direction.ASC, "id");
        List<PublicProductListService.ProductRow> rows = new ArrayList<>();
        for (Product p : Objects.requireNonNull(products.findAllByStatus("ACTIVE",
                PageRequest.of(zeroBasedPage, batchSize, order))))
            rows.add(new PublicProductListService.ProductRow(p.getId(), p.getCategoryId(), p.getName(), p.getSlug(),
                    p.getBrandName(), p.getProductType(), p.getStatus()));
        return rows;
    }
    @Override @Transactional(readOnly=true)
    public List<PublicProductListService.VariantRow> loadActiveVariantsForIds(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        List<PublicProductListService.VariantRow> rows = new ArrayList<>();
        for (ProductVariant v : Objects.requireNonNull(variants.findAllByProductIdInAndStatus(ids,"ACTIVE")))
            rows.add(new PublicProductListService.VariantRow(v.getId(),v.getProductId(),v.getStatus(),v.getPrice(),
                    v.getSalePrice(),v.getSaleStartAt(),v.getSaleEndAt()));
        return rows;
    }
    @Override @Transactional(readOnly=true)
    public List<PublicProductListService.ImageRow> loadImagesForIds(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        List<PublicProductListService.ImageRow> rows = new ArrayList<>();
        for (ProductImage im : Objects.requireNonNull(images.findAllByProductIdIn(ids)))
            rows.add(new PublicProductListService.ImageRow(im.getId(),im.getProductId(),im.getVariantId(),
                    im.getImageUrl(),im.getSortOrder(),im.getIsPrimary()));
        return rows;
    }
    @Override @Transactional(readOnly=true)
    public PublicProductListService.CatalogSnapshot load(){
        List<PublicProductListService.ProductRow> ps=new ArrayList<>();
        for(Product p:Objects.requireNonNull(products.findAllByStatus("ACTIVE")))
            ps.add(new PublicProductListService.ProductRow(p.getId(),p.getCategoryId(),p.getName(),p.getSlug(),
                    p.getBrandName(),p.getProductType(),p.getStatus()));
        List<PublicProductListService.CategoryRow> cs=new ArrayList<>();
        for(Category c:Objects.requireNonNull(categories.findAllByStatus("ACTIVE")))
            cs.add(new PublicProductListService.CategoryRow(c.getId(),c.getParentId(),c.getStatus()));
        List<PublicProductListService.VariantRow> vs=new ArrayList<>();
        for(ProductVariant v:Objects.requireNonNull(variants.findAllByStatus("ACTIVE")))
            vs.add(new PublicProductListService.VariantRow(v.getId(),v.getProductId(),v.getStatus(),v.getPrice(),
                    v.getSalePrice(),v.getSaleStartAt(),v.getSaleEndAt()));
        List<PublicProductListService.ImageRow> is=new ArrayList<>();
        for(ProductImage im:Objects.requireNonNull(images.findAll()))
            is.add(new PublicProductListService.ImageRow(im.getId(),im.getProductId(),im.getVariantId(),
                    im.getImageUrl(),im.getSortOrder(),im.getIsPrimary()));
        return new PublicProductListService.CatalogSnapshot(ps,cs,vs,is);
    }
}
