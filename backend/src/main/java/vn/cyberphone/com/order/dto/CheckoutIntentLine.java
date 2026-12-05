package cyberphone.com.order.dto;

/** Client-requested variant/quantity; untrusted until compared with owner-scoped Cart. */
public record CheckoutIntentLine(long variantId, int quantity) {
    public CheckoutIntentLine {
        if (variantId<=0 || quantity<1 || quantity>20)
            throw new IllegalArgumentException("invalid checkout cart line");
    }
}
