package cyberphone.com.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutCouponSnapshot;
import cyberphone.com.discount.service.DiscountQuoteEvaluationPolicy;
import cyberphone.com.order.dto.CheckoutIntent;
import cyberphone.com.order.dto.CheckoutIntentLine;
import cyberphone.com.order.dto.CheckoutPricedSku;
import cyberphone.com.order.dto.CheckoutQuote;
import cyberphone.com.order.dto.CheckoutQuoteLine;

/** CODE0035: pure V3.6 server-authoritative money policy. No persistence or HTTP.
 * Input SKU and voucher snapshots must originate from database locks INSIDE the same
 * future commit transaction. Client requests never supply price, total or a voucher discount.
 * Money: SQL DECIMAL(19,2). Coupon PERCENT rounded HALF_UP ONCE for the entire order.
 */
public final class CheckoutQuotePolicy {
    private CheckoutQuotePolicy() {}
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("30000.00");
    private static final BigDecimal MAX = new BigDecimal("99999999999999999.99");

    public static final class QuoteUnavailable extends IllegalStateException {
        public QuoteUnavailable(String message) { super(message); }
    }
    private static QuoteUnavailable blocked(String why) { return new QuoteUnavailable(why); }
    private static BigDecimal money(BigDecimal value, String why) {
        if (value==null) throw blocked("missing "+why);
        try {
            BigDecimal result=value.setScale(2,RoundingMode.UNNECESSARY);
            if (result.signum()<0 || result.compareTo(MAX)>0) throw blocked("out of range "+why);
            return result;
        } catch (ArithmeticException e) { throw blocked("sub-cent money "+why); }
    }
    private static BigDecimal add(BigDecimal a, BigDecimal b) { return money(a.add(b),"money sum overflow"); }
    private static BigDecimal subtract(BigDecimal a, BigDecimal b) { return money(a.subtract(b),"negative money difference"); }
    private static boolean within(LocalDateTime now,LocalDateTime from,LocalDateTime until) {
        if (from!=null && until!=null && !from.isBefore(until)) throw blocked("invalid active period");
        return (from==null || !now.isBefore(from)) && (until==null || now.isBefore(until));
    }

    public static CheckoutQuote calculate(CheckoutIntent intent, CheckoutQuoteSource.Inputs locked,
            LocalDateTime serverNow) {
        Objects.requireNonNull(intent,"validated CheckoutIntent");
        Objects.requireNonNull(locked,"locked database observations");
        Objects.requireNonNull(serverNow,"server time");
        if (!"VND".equals(intent.currency())) throw blocked("VND only");
        List<CheckoutIntentLine> cart=intent.cartLines();
        List<CheckoutPricedSku> database=locked.skus();
        if (cart.isEmpty() || cart.size()!=database.size()) throw blocked("cart/price snapshot mismatch");
        List<CheckoutQuoteLine> result=new ArrayList<>(cart.size());
        BigDecimal subtotal=ZERO, skuDiscountTotal=ZERO, merchandise=ZERO;
        for (int i=0;i<cart.size();i++) {
            CheckoutIntentLine requested=cart.get(i);
            CheckoutPricedSku sku=database.get(i);
            if (sku==null || sku.variantId()!=requested.variantId()) throw blocked("unsorted/unknown SKU");
            if (!"ACTIVE".equals(sku.variantStatus()) || !"ACTIVE".equals(sku.productStatus()))
                throw blocked("inactive SKU/product");
            if (sku.skuCode()==null || sku.skuCode().isBlank() || sku.productName()==null
                    || sku.productName().isBlank() || sku.variantName()==null || sku.variantName().isBlank())
                throw blocked("missing SKU/order snapshot");
            if (!"IPHONE".equals(sku.productType()) && !"ACCESSORY".equals(sku.productType()))
                throw blocked("unsupported product type");
            BigDecimal list=money(sku.listPrice(),"SKU list price");
            BigDecimal sell=list;
            if (sku.salePrice()!=null) {
                BigDecimal sale=money(sku.salePrice(),"SKU sale price");
                if (sale.compareTo(list)>0) throw blocked("sale greater than list");
                if (within(serverNow,sku.saleStartAt(),sku.saleEndAt())) sell=sale;
            } else if (sku.saleStartAt()!=null || sku.saleEndAt()!=null) {
                throw blocked("sale dates without a sale price");
            }
            BigDecimal lineList=money(list.multiply(BigDecimal.valueOf(requested.quantity())),"list amount");
            BigDecimal lineSelling=money(sell.multiply(BigDecimal.valueOf(requested.quantity())),"selling amount");
            BigDecimal lineSkuDiscount=subtract(lineList,lineSelling);
            subtotal=add(subtotal,lineList);
            skuDiscountTotal=add(skuDiscountTotal,lineSkuDiscount);
            merchandise=add(merchandise,lineSelling);
            result.add(new CheckoutQuoteLine(sku.variantId(),requested.quantity(),sku.productName(),
                    sku.skuCode(),sku.variantName(),sku.productType(),list,sell,
                    lineList,lineSkuDiscount,lineSelling));
        }
        if (subtract(subtotal,skuDiscountTotal).compareTo(merchandise)!=0)
            throw blocked("merchandise sum mismatch");
        CheckoutCouponSnapshot coupon=locked.coupon();
        BigDecimal couponAmount=ZERO;
        Long discountId=null; String discountCode=null;
        if (intent.couponCode()==null) {
            if (coupon!=null) throw blocked("unexpected coupon");
        } else {
            // CODE0064: share the exact server-side voucher eligibility/money rules
            // with the read-only Discount candidate; no coupon usage is changed here.
            try {
                couponAmount=DiscountQuoteEvaluationPolicy.calculate(intent.couponCode(),coupon,
                        merchandise,serverNow);
            } catch (IllegalStateException denied) {
                throw blocked(denied.getMessage());
            }
            discountId=coupon.id(); discountCode=coupon.code();
        }
        BigDecimal delivery="DELIVERY".equals(intent.fulfillmentMethod())?DELIVERY_FEE:ZERO;
        if (!"DELIVERY".equals(intent.fulfillmentMethod()) && !"PICKUP".equals(intent.fulfillmentMethod()))
            throw blocked("unknown fulfillment method");
        // Current DD_V36 SHIPPING = 30000 VND DELIVERY / 0 PICKUP.
        // A user-supplied shippingQuoteRef is NOT a monetary authority. If an external
        // shipping quote is needed later, add a server-side verification provider.
        if (intent.shippingQuoteRef()!=null) throw blocked("unverified shipping quote reference");
        BigDecimal grand=add(subtract(merchandise,couponAmount),delivery);
        return new CheckoutQuote(result,subtotal,skuDiscountTotal,merchandise,
                discountId,discountCode,couponAmount,delivery,grand);
    }
}
