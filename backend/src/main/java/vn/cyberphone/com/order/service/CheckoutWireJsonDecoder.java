package cyberphone.com.order.service;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import cyberphone.com.order.dto.CheckoutIntent;
import cyberphone.com.order.dto.CheckoutIntentLine;
import cyberphone.com.order.dto.CheckoutWireRequest;

/**
 * INTERNAL CODE0033 strict streaming decoder. Does not create an order, accept payment,
 * clear cart or register an HTTP endpoint. The future REST boundary MUST pass RAW bytes
 * and original Content-Type here; it must not deserialize into a Map first.
 * Decode failures never echo raw PII to the caller.
 */
public final class CheckoutWireJsonDecoder {
    private static final JsonFactory JSON=JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    private CheckoutWireJsonDecoder() { }

    public static CheckoutWireRequest decode(String contentType, byte[] raw) {
        CheckoutWireInputPolicy.requireContentType(contentType);
        CheckoutWireInputPolicy.requireUtf8(raw);
        try (JsonParser reader=JSON.createParser(raw)) {
            if (reader.nextToken()!=JsonToken.START_OBJECT) throw invalid();
            Set<String> seen=new HashSet<>();
            String key=null, fulfillment=null,payment=null,name=null,phone=null,address=null,coupon=null,quote=null,currency=null;
            List<CheckoutIntentLine> lines=null;
            JsonToken token;
            while ((token=reader.nextToken())!=JsonToken.END_OBJECT) {
                if (token!=JsonToken.FIELD_NAME) throw invalid();
                String field=reader.currentName();
                if (!seen.add(field)) throw invalid();
                JsonToken type=reader.nextToken();
                if (type==null) throw invalid();
                switch (field) {
                    case "idempotencyKey" -> key=requiredText(reader,type);
                    case "fulfillmentMethod" -> fulfillment=requiredText(reader,type);
                    case "paymentMethod" -> payment=requiredText(reader,type);
                    case "recipientName" -> name=requiredText(reader,type);
                    case "recipientPhone" -> phone=requiredText(reader,type);
                    case "deliveryAddress" -> address=nullableText(reader,type);
                    case "couponCode" -> coupon=nullableText(reader,type);
                    case "shippingQuoteRef" -> quote=nullableText(reader,type);
                    case "currency" -> currency=requiredText(reader,type);
                    case "cartLines" -> lines=readLines(reader,type);
                    default -> throw invalid();
                }
            }
            if (reader.nextToken()!=null) throw invalid();
            if (seen.size()<7 || key==null || fulfillment==null || payment==null || name==null
                    || phone==null || currency==null || lines==null) throw invalid();
            return new CheckoutWireRequest(key,new CheckoutIntent(fulfillment,payment,name,phone,
                    address,coupon,quote,currency,lines));
        } catch (IOException | IllegalArgumentException malformed) {
            throw invalid();
        }
    }

    private static List<CheckoutIntentLine> readLines(JsonParser reader, JsonToken token) throws IOException {
        if (token!=JsonToken.START_ARRAY) throw invalid();
        List<CheckoutIntentLine> lines=new ArrayList<>();
        while ((token=reader.nextToken())!=JsonToken.END_ARRAY) {
            if (token!=JsonToken.START_OBJECT || lines.size()>=200) throw invalid();
            Long id=null;
            Integer quantity=null;
            Set<String> seen=new HashSet<>();
            while ((token=reader.nextToken())!=JsonToken.END_OBJECT) {
                if (token!=JsonToken.FIELD_NAME) throw invalid();
                String field=reader.currentName();
                if (!seen.add(field)) throw invalid();
                JsonToken value=reader.nextToken();
                if ("variantId".equals(field)) {
                    if (value!=JsonToken.VALUE_NUMBER_INT || (reader.getNumberType()!=JsonParser.NumberType.INT
                            && reader.getNumberType()!=JsonParser.NumberType.LONG)) throw invalid();
                    id=reader.getLongValue();
                } else if ("quantity".equals(field)) {
                    if (value!=JsonToken.VALUE_NUMBER_INT || reader.getNumberType()!=JsonParser.NumberType.INT)
                        throw invalid();
                    quantity=reader.getIntValue();
                } else throw invalid();
            }
            if (id==null || quantity==null) throw invalid();
            lines.add(new CheckoutIntentLine(id,quantity));
        }
        return List.copyOf(lines);
    }
    private static String requiredText(JsonParser reader,JsonToken token) throws IOException {
        if (token!=JsonToken.VALUE_STRING) throw invalid();
        return reader.getText();
    }
    private static String nullableText(JsonParser reader,JsonToken token) throws IOException {
        if (token==JsonToken.VALUE_NULL) return null;
        return requiredText(reader,token);
    }
    private static CheckoutWireInputPolicy.InvalidRequest invalid() {
        return new CheckoutWireInputPolicy.InvalidRequest();
    }
}
