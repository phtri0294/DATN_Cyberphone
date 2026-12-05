package cyberphone.com.order.dto;

/** Immutable observation from a row acquired with PESSIMISTIC_WRITE. Not a reservation. */
public record CheckoutStockSnapshot(long variantId, int onHand, int reserved, int available, int version) {
    public CheckoutStockSnapshot {
        if (variantId<=0 || onHand<0 || reserved<0 || reserved>onHand
                || available != onHand-reserved || version<0)
            throw new IllegalArgumentException("inconsistent InventoryBalance row");
    }
}
