package cyberphone.com.order.service;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Protocol guard for FUTURE Checkout POST. Not connected to Spring HTTP boundary. */
public final class CheckoutWireInputPolicy {
    public static final int MAX_JSON_BYTES = 32768;
    private static final Pattern CONTENT_TYPE=Pattern.compile(
            "(?i)^application/json(?:[ \t]*;[ \t]*charset[ \t]*=[ \t]*(?:utf-8|\"utf-8\"))?$");
    private CheckoutWireInputPolicy() { }
    public static final class InvalidRequest extends IllegalArgumentException {
        public InvalidRequest() { super("invalid checkout request"); }
    }
    public static void requireContentType(String mediaType) {
        if (mediaType==null || mediaType.isEmpty() || mediaType.length()>128)
            throw new InvalidRequest();
        for (int i=0;i<mediaType.length();i++) {
            char c=mediaType.charAt(i);
            if ((c<0x20 && c!='\t') || c>0x7e) throw new InvalidRequest();
        }
        if (!CONTENT_TYPE.matcher(mediaType.strip()).matches()) throw new InvalidRequest();
    }
    public static void requireUtf8(byte[] body) {
        if (body==null || body.length==0 || body.length>MAX_JSON_BYTES)
            throw new InvalidRequest();
        if (body.length>=3 && (body[0]&0xff)==0xef && (body[1]&0xff)==0xbb && (body[2]&0xff)==0xbf)
            throw new InvalidRequest();
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body));
        } catch (CharacterCodingException malformed) {
            throw new InvalidRequest();
        }
    }
}
