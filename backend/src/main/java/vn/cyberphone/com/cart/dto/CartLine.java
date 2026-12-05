package cyberphone.com.cart.dto;

/** Public read-only cart line DTO; ID serialized as a string (BIGINT transport rule). */
public record CartLine(String variantId, int quantity, String displayPrice,
                       boolean availableForCheckout) { }
