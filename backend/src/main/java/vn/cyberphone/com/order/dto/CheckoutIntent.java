package cyberphone.com.order.dto;

import java.text.Normalizer;
import java.util.Objects;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * CODE0032 INTERNAL REQUEST INTENT (V1 candidate) -- not an HTTP DTO or order writer.
 * No userId, unit price, stock value or client-computed total is trusted.
 * An authoritative order writer must revalidate cart/price/shipping/coupon in its DB transaction.
 * shippingQuoteRef is a hint only and MUST be verified by a server-side quote provider.
 */
public record CheckoutIntent(String fulfillmentMethod, String paymentMethod,
        String recipientName, String recipientPhone, String deliveryAddress,
        String couponCode, String shippingQuoteRef, String currency,
        List<CheckoutIntentLine> cartLines) {

    public CheckoutIntent {
        fulfillmentMethod = exactChoice(fulfillmentMethod, "fulfillmentMethod", "DELIVERY", "PICKUP");
        paymentMethod = exactChoice(paymentMethod, "paymentMethod", "COD", "QR");
        recipientName = normalizedHuman(recipientName, "recipientName", 150, true);
        recipientPhone = Objects.requireNonNull(recipientPhone, "recipientPhone");
        if (!recipientPhone.matches("(?:0[0-9]{8,10}|\\+[1-9][0-9]{7,14})"))
            throw new IllegalArgumentException("invalid recipientPhone");
        deliveryAddress = normalizedHuman(deliveryAddress, "deliveryAddress", 500,
                fulfillmentMethod.equals("DELIVERY"));
        if (fulfillmentMethod.equals("PICKUP") && deliveryAddress != null)
            throw new IllegalArgumentException("PICKUP must not provide deliveryAddress");
        couponCode = optionalAscii(couponCode, "couponCode", "[A-Z0-9_-]{1,60}");
        shippingQuoteRef = optionalAscii(shippingQuoteRef, "shippingQuoteRef", "[A-Za-z0-9_-]{1,100}");
        if (fulfillmentMethod.equals("PICKUP") && shippingQuoteRef != null)
            throw new IllegalArgumentException("PICKUP must not provide shipping quote");
        if (!"VND".equals(currency)) throw new IllegalArgumentException("unsupported currency");
        Objects.requireNonNull(cartLines,"requested cart lines");
        if (cartLines.isEmpty() || cartLines.size()>200)
            throw new IllegalArgumentException("cart line count invalid");
        List<CheckoutIntentLine> sorted=new ArrayList<>(cartLines);
        if (sorted.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("null cart line");
        sorted.sort(Comparator.comparingLong(CheckoutIntentLine::variantId));
        for (int i=1; i<sorted.size(); i++) {
            if (sorted.get(i-1).variantId()==sorted.get(i).variantId())
                throw new IllegalArgumentException("duplicate variant in requested cart");
        }
        cartLines=List.copyOf(sorted); // Same intent regardless of client line ordering.
    }
    private static String exactChoice(String value, String name, String a, String b) {
        if (!a.equals(value) && !b.equals(value))
            throw new IllegalArgumentException("invalid "+name);
        return value;
    }
    private static String normalizedHuman(String input, String name, int maxUtf16, boolean required) {
        if (input == null) {
            if (required) throw new IllegalArgumentException("missing "+name);
            return null;
        }
        String value=Normalizer.normalize(input,Normalizer.Form.NFC).strip();
        if (value.isEmpty()) {
            if (required) throw new IllegalArgumentException("empty "+name);
            return null;
        }
        if (value.length()>maxUtf16) throw new IllegalArgumentException("too long "+name);
        for (int i=0; i<value.length(); i++) {
            char c=value.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i+1>=value.length() || !Character.isLowSurrogate(value.charAt(i+1)))
                    throw new IllegalArgumentException("invalid UTF16 "+name);
                i++;
            } else if (Character.isLowSurrogate(c) || Character.isISOControl(c)
                    || c=='\u2028' || c=='\u2029') {
                throw new IllegalArgumentException("unsafe character in "+name);
            }
        }
        return value;
    }
    private static String optionalAscii(String s,String name,String pattern) {
        if (s==null || s.isEmpty()) return null;
        if (!s.matches(pattern)) throw new IllegalArgumentException("invalid "+name);
        return s;
    }
}
