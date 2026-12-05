package cyberphone.com.cart.service;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import java.io.IOException;

/**
 * RC-09 candidate: strict wire-JSON reader for a future PUT Cart REST boundary.
 * NOT wired to HTTP, JPA or mutation. This is a deliberately narrow protocol:
 * one JSON object with exactly one field named "quantity" and an INT 1..20.
 *
 * Streaming duplicate detection must occur BEFORE materializing a Map, since
 * a Map silently loses duplicate JSON keys (including escaped-equivalent names).
 * A limit of 1024 input bytes bounds parsing work; HTTP content-type and body
 * limits still need to be enforced by the future REST boundary.
 *
 * CODE0027: strict UTF-8 pre-validation runs before Jackson, including malformed
 * sequences and UTF-8 BOM. Jackson/Spring runtime tests still NOT_RUN offline.
 */
public final class SelfCartPutWireJsonDecoder {
    public static final int MAX_JSON_BYTES = 1024;
    private static final JsonFactory STRICT_FACTORY = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    private SelfCartPutWireJsonDecoder() { }

    public static SelfCartPutRequestPolicy.ValidatedQuantity decode(byte[] jsonUtf8) {
        if (jsonUtf8 == null || jsonUtf8.length == 0 || jsonUtf8.length > MAX_JSON_BYTES)
            throw new SelfCartPutRequestPolicy.InvalidBody();
        CartPutWireInputPolicy.requireWellFormedUtf8(jsonUtf8);
        try (JsonParser reader = STRICT_FACTORY.createParser(jsonUtf8)) {
            if (reader.nextToken() != JsonToken.START_OBJECT) throw new SelfCartPutRequestPolicy.InvalidBody();
            if (reader.nextToken() != JsonToken.FIELD_NAME || !"quantity".equals(reader.currentName()))
                throw new SelfCartPutRequestPolicy.InvalidBody();
            if (reader.nextToken() != JsonToken.VALUE_NUMBER_INT
                    || reader.getNumberType() != JsonParser.NumberType.INT)
                throw new SelfCartPutRequestPolicy.InvalidBody();
            int quantity = reader.getIntValue();
            if (reader.nextToken() != JsonToken.END_OBJECT || reader.nextToken() != null)
                throw new SelfCartPutRequestPolicy.InvalidBody();
            return SelfCartPutRequestPolicy.requireQuantityOnly(java.util.Map.of("quantity", quantity));
        } catch (IOException malformed) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
    }
}
