package cyberphone.com.order.dto;

/** Advisory-only line, not a SalesOrder/OrderItem and never a reserved SKU. */
public record CheckoutReadinessLine(String variantId, int quantity,
                                    String advisoryUnitPrice, String advisoryLineSubtotal,
                                    boolean currentlyEligible) { }
