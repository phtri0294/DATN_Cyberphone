package cyberphone.com.cart.service;

import java.util.Map;

/**
 * RC-09 request-body validation candidate, intentionally NOT connected to HTTP.
 * Expected JSON body (after a strict JSON parser): exactly {"quantity": integer},
 * with 1 <= quantity <= 20. No userId, price, stock, unknown fields or decimals.
 *
 * Typical Jackson Object -> LinkedHashMap conversion produces Integer for small
 * integral JSON numbers, Long/BigInteger for large values, Double for decimals,
 * Boolean for boolean. Only Integer is accepted: no numeric/string coercion.
 *
 * The future REST layer MUST enforce valid JSON, object body and content type;
 * calling this validator on an arbitrary application map is not an HTTP test.
 */
public final class SelfCartPutRequestPolicy {
    private SelfCartPutRequestPolicy() { }

    public record ValidatedQuantity(int quantity) { }

    public static final class InvalidBody extends IllegalArgumentException {
        public InvalidBody() { super("INVALID_QUANTITY_OR_BODY"); }
    }

    public static ValidatedQuantity requireQuantityOnly(Object decodedBody) {
        if (!(decodedBody instanceof Map<?, ?> map)
                || map.size() != 1 || !map.containsKey("quantity")) {
            throw new InvalidBody();
        }
        Object quantity = map.get("quantity");
        if (!(quantity instanceof Integer number) || number < 1 || number > 20) {
            throw new InvalidBody();
        }
        return new ValidatedQuantity(number);
    }
}
