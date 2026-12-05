package cyberphone.com.cart.service;

/**
 * RC-09/RC-10 shared path-segment policy. A positive SQL BIGINT is supplied in
 * the URL as decimal digits (no sign, whitespace, exponent or floating point).
 * Does not accept userId from any HTTP request. Pure JDK, independently testable.
 *
 * Note: numeric strings with leading zeroes retain the CODE0025 behavior.
 * This parser performs no database reads or writes.
 */
public final class CartVariantIdPolicy {
    private CartVariantIdPolicy() { }

    public static final class InvalidVariantId extends IllegalArgumentException {
        public InvalidVariantId() { super("INVALID_VARIANT_ID"); }
    }

    public static long requirePositiveBigint(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > 19) throw new InvalidVariantId();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c < '0' || c > '9') throw new InvalidVariantId();
        }
        final long id;
        try { id = Long.parseLong(raw); }
        catch (NumberFormatException overflow) { throw new InvalidVariantId(); }
        if (id <= 0) throw new InvalidVariantId();
        return id;
    }
}
