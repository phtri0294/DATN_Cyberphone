package cyberphone.com.cart.service;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * CODE0027, CART-PUT-04 candidate: protocol checks for a FUTURE HTTP PUT cart item.
 * Pure JDK so byte-level UTF-8 and media-type decisions can be exercised offline.
 * No HTTP route, persistence or security permission is enabled by this class.
 *
 * The actual Spring REST boundary MUST pass the raw Content-Type header and raw
 * request bytes here before calling SelfCartPutWireJsonDecoder. Do not use a
 * framework-decoded Map: it can lose duplicate JSON names before validation.
 */
public final class CartPutWireInputPolicy {
    private static final int MAX_MEDIA_TYPE_CHARS = 128;
    private static final Pattern JSON_UTF8 = Pattern.compile(
            "(?i)^application/json(?:[ \\t]*;[ \\t]*charset[ \\t]*=[ \\t]*(?:utf-8|\"utf-8\"))?$");

    private CartPutWireInputPolicy() { }

    /** Only application/json, optionally with a single UTF-8 charset parameter.
     * Never accept implicit conversion of text/plain, +json, multiple/conflicting
     * charset parameters or comma-coalesced duplicate Content-Type headers.
     */
    public static void requireJsonContentType(String contentType) {
        if (contentType == null || contentType.isEmpty()
                || contentType.length() > MAX_MEDIA_TYPE_CHARS) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
        for (int i = 0; i < contentType.length(); i++) {
            char c = contentType.charAt(i);
            if ((c < 0x20 && c != '\t') || c > 0x7e) {
                throw new SelfCartPutRequestPolicy.InvalidBody();
            }
        }
        if (!JSON_UTF8.matcher(contentType.strip()).matches()) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
    }

    /** Reject malformed UTF-8 byte sequences instead of accepting replacement U+FFFD,
     * and reject the optional UTF-8 BOM to require a canonical JSON wire format.
     * JSON syntax, duplicate fields, numbers and EOF are checked by Jackson later.
     */
    public static void requireWellFormedUtf8(byte[] rawBody) {
        if (rawBody == null || rawBody.length == 0
                || rawBody.length > SelfCartPutWireJsonDecoder.MAX_JSON_BYTES) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
        if (rawBody.length >= 3 && (rawBody[0] & 0xff) == 0xef
                && (rawBody[1] & 0xff) == 0xbb
                && (rawBody[2] & 0xff) == 0xbf) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(rawBody));
        } catch (CharacterCodingException malformed) {
            throw new SelfCartPutRequestPolicy.InvalidBody();
        }
    }
}
