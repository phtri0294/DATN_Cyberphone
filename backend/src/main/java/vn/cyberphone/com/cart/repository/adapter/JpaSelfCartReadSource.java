package cyberphone.com.cart.repository.adapter;


import cyberphone.com.cart.service.SelfCartReadService;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.cart.entity.CartItem;
import cyberphone.com.catalog.entity.Category;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.catalog.repository.CategoryRepository;
import cyberphone.com.warehouse.repository.InventoryBalanceRepository;
import cyberphone.com.catalog.repository.ProductRepository;
import cyberphone.com.catalog.repository.ProductVariantRepository;

/**
 * Candidate JPA adapter: every cart row is selected by VERIFIED principal.sub.
 * No SQL/JPQL/native query; NO stock mutation. Read consistency across queries
 * and N+1 query performance require actual SQL Server/Hibernate tests.
 */
public class JpaSelfCartReadSource implements SelfCartReadService.SnapshotSource {
    private final CartItemRepository carts;
    private final ProductVariantRepository variants;
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final InventoryBalanceRepository inventory;
    public JpaSelfCartReadSource(CartItemRepository carts, ProductVariantRepository variants,
                                 ProductRepository products, CategoryRepository categories,
                                 InventoryBalanceRepository inventory) {
        this.carts=Objects.requireNonNull(carts);
        this.variants=Objects.requireNonNull(variants);
        this.products=Objects.requireNonNull(products);
        this.categories=Objects.requireNonNull(categories);
        this.inventory=Objects.requireNonNull(inventory);
    }
    @Override @Transactional(readOnly=true)
    public SelfCartReadService.CartSnapshot readOwnCart(long verifiedUserId) {
        if (verifiedUserId<=0) throw new IllegalArgumentException("verified user ID required");
        List<CartItem> cartItems=Objects.requireNonNull(
                carts.findAllByUserIdOrderByIdAsc(verifiedUserId),"cart items");
        List<SelfCartReadService.CategoryRow> categoryRows=new ArrayList<>();
        for (Category c:categories.findAllByStatus("ACTIVE")) {
            if (c==null || c.getId()==null) throw new IllegalStateException("invalid categories");
            categoryRows.add(new SelfCartReadService.CategoryRow(c.getId(),c.getParentId(),c.getStatus()));
        }
        List<SelfCartReadService.CartRow> result=new ArrayList<>();
        for (CartItem item:cartItems) {
            if (item==null || !Objects.equals(item.getUserId(),verifiedUserId)
                    || item.getVariantId()==null || item.getQuantity()==null)
                throw new IllegalStateException("cart contains cross-user or malformed row");
            ProductVariant variant=variants.findById(item.getVariantId()).orElse(null);
            Product product=variant!=null && variant.getProductId()!=null
                    ?products.findById(variant.getProductId()).orElse(null):null;
            InventoryBalance stock=inventory.findById(item.getVariantId()).orElse(null);
            result.add(new SelfCartReadService.CartRow(
                    verifiedUserId,item.getVariantId(),item.getQuantity(),
                    variant==null?null:variant.getStatus(), product==null?null:product.getId(),
                    product==null?null:product.getStatus(), product==null?null:product.getCategoryId(),
                    variant==null?null:variant.getPrice(),variant==null?null:variant.getSalePrice(),
                    variant==null?null:variant.getSaleStartAt(),variant==null?null:variant.getSaleEndAt(),
                    stock==null?null:stock.getOnHand(),stock==null?null:stock.getReserved()));
        }
        return new SelfCartReadService.CartSnapshot(result,categoryRows);
    }
}
