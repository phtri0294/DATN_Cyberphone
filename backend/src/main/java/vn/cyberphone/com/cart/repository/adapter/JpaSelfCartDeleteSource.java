package cyberphone.com.cart.repository.adapter;

import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.cart.service.SelfCartDeleteService;

/** Transactional derived-repository DELETE, constrained by verified userId AND variantId.
 * Never changes InventoryBalance, InventoryMovement, OrderItem, or coupon. DB test PENDING.
 */
public class JpaSelfCartDeleteSource implements SelfCartDeleteService.OwnLineDeleter {
    private final CartItemRepository carts;
    public JpaSelfCartDeleteSource(CartItemRepository carts) { this.carts=Objects.requireNonNull(carts); }
    @Override @Transactional
    public long deleteOwnLine(long verifiedUserId, long variantId) {
        if (verifiedUserId<=0 || variantId<=0) throw new IllegalArgumentException("invalid trusted IDs");
        long removed=carts.deleteByUserIdAndVariantId(verifiedUserId,variantId);
        if (removed<0 || removed>1) throw new IllegalStateException("unique CartItem invariant violated");
        return removed;
    }
}
