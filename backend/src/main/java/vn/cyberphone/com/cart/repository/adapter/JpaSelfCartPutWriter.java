package cyberphone.com.cart.repository.adapter;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import cyberphone.com.cart.entity.CartItem;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.cart.service.SelfCartPutService;

/**
 * Owner-scoped derived-JPA row lookup and save; must join outer service transaction
 * AFTER AppUser PESSIMISTIC_WRITE lock. SQL Server sequence generates new cart PK.
 * No inventory, price, coupon, order, or stock adjustment here.
 */
public final class JpaSelfCartPutWriter implements SelfCartPutService.OwnLineUpserter {
    private final CartItemRepository carts;
    private final Clock clock;
    public JpaSelfCartPutWriter(CartItemRepository carts, Clock clock) {
        this.carts=Objects.requireNonNull(carts);
        this.clock=Objects.requireNonNull(clock);
    }
    @Override public void upsert(long trustedUserId, long variantId, int quantity) {
        if (trustedUserId<=0 || variantId<=0 || quantity<1 || quantity>20)
            throw new IllegalArgumentException("invalid cart upsert");
        CartItem row=carts.findByUserIdAndVariantId(trustedUserId,variantId).orElse(null);
        LocalDateTime now=LocalDateTime.ofInstant(clock.instant(),java.time.ZoneOffset.UTC);
        if (row==null) {
            row=new CartItem();
            row.setUserId(trustedUserId);
            row.setVariantId(variantId);
            row.setCreatedAt(now);
        } else if (!Objects.equals(row.getUserId(),trustedUserId)
                || !Objects.equals(row.getVariantId(),variantId)) {
            throw new IllegalStateException("cart row ownership inconsistent");
        }
        row.setQuantity(quantity);
        row.setUpdatedAt(now);
        carts.saveAndFlush(row);
    }
}
