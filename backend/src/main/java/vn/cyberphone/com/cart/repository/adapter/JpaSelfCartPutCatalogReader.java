package cyberphone.com.cart.repository.adapter;

import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.repository.ProductVariantRepository;
import cyberphone.com.cart.service.SelfCartPutPreflightService;

/** READ-ONLY SKU/Product state adapter for RC-09 preflight. Not a write adapter. */
public class JpaSelfCartPutCatalogReader implements SelfCartPutPreflightService.VariantStatusReader {
    private final ProductVariantRepository variants;
    private final ProductRepository products;
    public JpaSelfCartPutCatalogReader(ProductVariantRepository variants, ProductRepository products) {
        this.variants=Objects.requireNonNull(variants);this.products=Objects.requireNonNull(products);
    }
    @Override @Transactional(readOnly=true)
    public SelfCartPutPreflightService.VariantStatus read(long variantId) {
        if (variantId<=0) throw new IllegalArgumentException("invalid variantId");
        ProductVariant sku=variants.findById(variantId).orElse(null);
        if (sku==null) return new SelfCartPutPreflightService.VariantStatus(false,false,false);
        Product product=sku.getProductId()==null?null:products.findById(sku.getProductId()).orElse(null);
        return new SelfCartPutPreflightService.VariantStatus(true,
                "ACTIVE".equals(sku.getStatus()), product!=null && "ACTIVE".equals(product.getStatus()));
    }
}
