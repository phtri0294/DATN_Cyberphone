package cyberphone.com.order.service;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutIntent;

/**
 * V1 SHA256 fingerprint for normalized request intent + requested cart lines.
 * The client cart/quote is UNTRUSTED until a transaction validates actual CartItem,
 * current SKU prices, stock availability, coupon and server-issued quote.
 * Cart may change after checkout; replay compares this original request fingerprint
 * to stored hash and returns the stored order by owner-scoped key, without reading
 * or rehashing the current cart. The writer is not implemented in CODE0032.
 *
 * Uses binary length prefixes + NULL sentinel, not ambiguous string joins or raw JSON.
 * Version changes require separate contract negotiation/migration; never rewrite
 * existing request_hash values when canonicalization rules change.
 */
public final class CheckoutFingerprintPolicy {
    public static final String VERSION = "CP-V36-CHECKOUT-INTENT-V1";
    private CheckoutFingerprintPolicy() { }
    public static String sha256(CheckoutIntent intent) {
        Objects.requireNonNull(intent,"validated intent");
        try {
            ByteArrayOutputStream out=new ByteArrayOutputStream(512);
            DataOutputStream data=new DataOutputStream(out);
            field(data,VERSION);
            field(data,intent.fulfillmentMethod());
            field(data,intent.paymentMethod());
            field(data,intent.recipientName());
            field(data,intent.recipientPhone());
            field(data,intent.deliveryAddress());
            field(data,intent.couponCode());
            field(data,intent.shippingQuoteRef());
            field(data,intent.currency());
            data.writeInt(intent.cartLines().size());
            for (cyberphone.com.order.dto.CheckoutIntentLine item : intent.cartLines()) {
                data.writeLong(item.variantId());
                data.writeInt(item.quantity());
            }
            data.flush();
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(out.toByteArray()));
        } catch (IOException | NoSuchAlgorithmException failure) {
            throw new IllegalStateException("cannot compute SHA-256",failure);
        }
    }
    private static void field(DataOutputStream data,String value) throws IOException {
        if (value==null) { data.writeInt(-1);return; }
        byte[] bytes=value.getBytes(StandardCharsets.UTF_8); // validated CheckoutIntent, no lone surrogates
        data.writeInt(bytes.length);
        data.write(bytes);
    }
}
