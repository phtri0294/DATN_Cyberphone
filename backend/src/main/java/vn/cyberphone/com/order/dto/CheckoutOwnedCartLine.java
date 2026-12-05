package cyberphone.com.order.dto;

/** CartItem observation from an owner-filtered repository, never from HTTP body. */
public record CheckoutOwnedCartLine(long ownerUserId, long variantId, int quantity) {
    public CheckoutOwnedCartLine {
        if (ownerUserId <= 0 || variantId <= 0 || quantity < 1 || quantity > 20)
            throw new IllegalArgumentException("invalid authoritative cart line");
    }
}
