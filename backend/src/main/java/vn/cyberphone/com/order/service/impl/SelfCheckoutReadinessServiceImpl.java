package cyberphone.com.order.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import cyberphone.com.cart.dto.CartData;
import cyberphone.com.cart.dto.CartLine;
import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.order.dto.CheckoutReadinessData;
import cyberphone.com.order.dto.CheckoutReadinessLine;
import cyberphone.com.order.service.SelfCheckoutReadinessService;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * No writes, no JPA Entity mutation, no @Transactional(write), no payment calls.
 * The self-cart reader owns JWT principal's user-scoped snapshot and RBAC check.
 * All numbers are advisory; actual prices/stock can change immediately after read.
 */
public final class SelfCheckoutReadinessServiceImpl implements SelfCheckoutReadinessService {
    private static final BigDecimal MAX_MONEY = new BigDecimal("99999999999999999.99");
    private final SelfCartReadService ownCart;

    public SelfCheckoutReadinessServiceImpl(SelfCartReadService ownCart) {
        this.ownCart=Objects.requireNonNull(ownCart,"verified cart source");
    }

    @Override public CheckoutReadinessData inspectForVerifiedSelf(AccessRequestGate.Principal principal) {
        Objects.requireNonNull(principal,"verified principal required");
        CartData cart=Objects.requireNonNull(ownCart.getForVerifiedSelf(principal),"missing cart data");
        if (!cart.cartDoesNotReserveStock()) throw new IllegalStateException("invalid cart contract");
        String observedAt=Objects.requireNonNull(cart.priceAsOf(),"cart snapshot timestamp");
        if (observedAt.isBlank()) throw new IllegalStateException("empty observation time");
        List<CheckoutReadinessLine> lines=new ArrayList<>();
        List<String> blockers=new ArrayList<>();
        Set<Long> ids=new HashSet<>();
        BigDecimal subtotal=BigDecimal.ZERO.setScale(2);
        for (CartLine line:cart.items()) {
            if (line==null) throw new IllegalStateException("null cart line");
            long sku=positiveCanonicalId(line.variantId());
            if (!ids.add(sku) || line.quantity()<1 || line.quantity()>20)
                throw new IllegalStateException("inconsistent cart rows");
            boolean eligible=line.availableForCheckout();
            BigDecimal price=null, extended=null;
            // An unavailable (including inactive) SKU may have no public price.
            if (eligible) {
                price=money(line.displayPrice());
                extended=price.multiply(BigDecimal.valueOf(line.quantity()));
                if (extended.compareTo(MAX_MONEY)>0)
                    throw new IllegalStateException("money overflow");
                subtotal=subtotal.add(extended);
                if (subtotal.compareTo(MAX_MONEY)>0)
                    throw new IllegalStateException("subtotal overflow");
            } else if (!blockers.contains("ITEM_UNAVAILABLE")) {
                blockers.add("ITEM_UNAVAILABLE");
            }
            lines.add(new CheckoutReadinessLine(Long.toString(sku),line.quantity(),
                    price==null?null:price.toPlainString(),
                    extended==null?null:extended.setScale(2).toPlainString(),eligible));
        }
        if (lines.isEmpty()) blockers.add("CART_EMPTY");
        boolean eligible=blockers.isEmpty();
        return new CheckoutReadinessData(lines, eligible?subtotal.toPlainString():null,
                eligible,blockers,observedAt,true,true);
    }

    private static long positiveCanonicalId(String value) {
        if (value==null || !value.matches("[1-9][0-9]{0,18}"))
            throw new IllegalStateException("invalid cart variant ID");
        try {
            long n=Long.parseLong(value);
            if (n<=0) throw new IllegalStateException("invalid variant ID");
            return n;
        } catch (NumberFormatException bad) {
            throw new IllegalStateException("invalid BIGINT identifier",bad);
        }
    }

    private static BigDecimal money(String value) {
        if (value==null || !value.matches("(?:0|[1-9][0-9]{0,16})\\.[0-9]{2}"))
            throw new IllegalStateException("invalid price format");
        try {
            BigDecimal amount=new BigDecimal(value).setScale(2,RoundingMode.UNNECESSARY);
            if (amount.compareTo(MAX_MONEY)>0) throw new IllegalStateException("money overflow");
            return amount;
        } catch (NumberFormatException | ArithmeticException bad) {
            throw new IllegalStateException("invalid money amount",bad);
        }
    }
}
