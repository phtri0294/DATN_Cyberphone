package cyberphone.com.order.repository.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cyberphone.com.cart.entity.CartItem;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.order.dto.CheckoutOwnedCartLine;
import cyberphone.com.order.service.CheckoutSubmissionGuard;

/** Owner-scoped CartItem reader; MUST be invoked AFTER shared AppUser row lock in one TX. */
public class JpaCheckoutOwnedCartReader implements CheckoutSubmissionGuard.OwnCartReader {
    private final CartItemRepository carts;
    public JpaCheckoutOwnedCartReader(CartItemRepository carts) {
        this.carts = Objects.requireNonNull(carts, "owner scoped CartItem repository");
    }
    @Override public List<CheckoutOwnedCartLine> readForVerifiedOwner(long owner) {
        if (owner <= 0) throw new IllegalArgumentException("invalid trusted owner");
        List<CartItem> rows = Objects.requireNonNull(
                carts.findAllByUserIdOrderByIdAsc(owner), "missing cart rows result");
        if (rows.size() > 200) throw new IllegalStateException("too many cart rows");
        List<CheckoutOwnedCartLine> snapshot = new ArrayList<>(rows.size());
        for (CartItem item : rows) {
            if (item == null || item.getUserId() == null || item.getUserId() != owner
                    || item.getVariantId() == null || item.getQuantity() == null)
                throw new IllegalStateException("cart owner/shape invariant violated");
            snapshot.add(new CheckoutOwnedCartLine(owner, item.getVariantId(), item.getQuantity()));
        }
        return List.copyOf(snapshot);
    }
}
