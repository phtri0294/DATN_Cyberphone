package cyberphone.com.order.repository.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.discount.entity.Discount;
import cyberphone.com.discount.repository.DiscountRepository;
import cyberphone.com.order.dto.CheckoutCouponSnapshot;
import cyberphone.com.order.dto.CheckoutPricedSku;
import cyberphone.com.order.service.CheckoutQuoteSource;

/** CODE0035: dormant JPA snapshot reader, NO checkout commit, mutation or HTTP entry.
 * Caller MUST already hold AppUser/cart and stock locks in the SAME outer transaction.
 * EntityManager locks guard Product/ProductVariant price changes and Discount usage_count.
 * The first lookup of coupon code is unlocked, but it is NEVER trusted until rechecked
 * under PESSIMISTIC_WRITE. Repository uses method-name (no native SQL/JPQL).
 */
public final class JpaCheckoutQuoteSource implements CheckoutQuoteSource {
    private final EntityManager entityManager;
    private final DiscountRepository discounts;
    public JpaCheckoutQuoteSource(EntityManager entityManager, DiscountRepository discounts) {
        this.entityManager=Objects.requireNonNull(entityManager);
        this.discounts=Objects.requireNonNull(discounts);
    }
    @Override public Inputs readLockedSortedVariants(List<Long> ids, String couponCode) {
        if (!entityManager.isJoinedToTransaction())
            throw new IllegalStateException("quote locks require an existing checkout transaction");
        Objects.requireNonNull(ids,"variants");
        if (ids.isEmpty() || ids.size()>200) throw new IllegalArgumentException("invalid cart size");
        long previous=0;
        for (Long id:ids) {
            if (id==null || id<=previous) throw new IllegalArgumentException("variants unsorted/duplicate");
            previous=id;
        }
        List<CheckoutPricedSku> result=new ArrayList<>(ids.size());
        for (long id:ids) {
            ProductVariant variant=entityManager.find(ProductVariant.class,id,LockModeType.PESSIMISTIC_READ);
            if (variant==null || variant.getProductId()==null || variant.getId()==null || variant.getId()!=id)
                throw new IllegalStateException("missing SKU");
            Product product=entityManager.find(Product.class,variant.getProductId(),LockModeType.PESSIMISTIC_READ);
            if (product==null || product.getId()==null || !product.getId().equals(variant.getProductId()))
                throw new IllegalStateException("missing parent product");
            result.add(new CheckoutPricedSku(id,variant.getSkuCode(),variant.getVariantName(),
                    product.getName(),product.getProductType(),product.getStatus(),variant.getStatus(),
                    variant.getPrice(),variant.getSalePrice(),variant.getSaleStartAt(),variant.getSaleEndAt()));
        }
        CheckoutCouponSnapshot coupon=null;
        if (couponCode!=null) {
            Discount found=discounts.findByCode(couponCode).orElseThrow(()->new IllegalStateException("coupon unavailable"));
            Discount locked=entityManager.find(Discount.class,found.getId(),LockModeType.PESSIMISTIC_WRITE);
            if (locked==null || !couponCode.equals(locked.getCode()) || locked.getId()==null ||
                    locked.getUsageCount()==null || locked.getVersion()==null)
                throw new IllegalStateException("coupon changed during lock");
            coupon=new CheckoutCouponSnapshot(locked.getId(),locked.getCode(),locked.getStatus(),
                    locked.getDiscountType(),locked.getDiscountValue(),locked.getMaxDiscount(),
                    locked.getMinMerchandiseAmount(),locked.getUsageLimit(),locked.getUsageCount(),
                    locked.getVersion(),locked.getStartAt(),locked.getEndAt());
        }
        return new Inputs(result,coupon);
    }
}
