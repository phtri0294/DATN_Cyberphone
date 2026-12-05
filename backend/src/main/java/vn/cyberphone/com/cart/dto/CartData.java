package cyberphone.com.cart.dto;

import java.util.List;
import java.util.Objects;

/** Response DTO. A GET never holds stock for subsequent checkout. */
public record CartData(List<CartLine> items, boolean cartDoesNotReserveStock, String priceAsOf) {
    public CartData {
        items = List.copyOf(Objects.requireNonNull(items, "items"));
        if (!cartDoesNotReserveStock) throw new IllegalArgumentException("cart read cannot reserve stock");
    }
}
