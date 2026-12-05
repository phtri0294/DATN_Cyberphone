package cyberphone.com.cart.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import cyberphone.com.cart.dto.CartData;
import cyberphone.com.cart.dto.CartLine;
import cyberphone.com.cart.service.SelfCartReadService;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0022: same CODE0021 cart decision logic, moved to concrete service implementation.
 * JPA adapters implement the ports declared on the service interface.
 * No checkout mutation or inventory reservation is performed.
 */
public final class SelfCartReadServiceImpl implements SelfCartReadService {
    private final CustomerRoleChecker roleChecker;
    private final SnapshotSource source;
    private final Clock clock;
    public SelfCartReadServiceImpl(CustomerRoleChecker roleChecker, SnapshotSource source, Clock clock) {
        this.roleChecker=Objects.requireNonNull(roleChecker);
        this.source=Objects.requireNonNull(source);
        this.clock=Objects.requireNonNull(clock);
    }
    @Override
    public CartData getForVerifiedSelf(AccessRequestGate.Principal principal) {
        Objects.requireNonNull(principal,"verified principal required");
        long trustedUserId=principal.userId();
        if (!roleChecker.hasAnyAssignedRole(trustedUserId)) throw new Forbidden();
        CartSnapshot snapshot=Objects.requireNonNull(source.readOwnCart(trustedUserId),"missing cart snapshot");
        Map<Long, CategoryRow> cats=new HashMap<>();
        for (CategoryRow c:snapshot.categories()) {
            if (c==null || c.id()<=0 || cats.putIfAbsent(c.id(),c)!=null)
                throw new IllegalStateException("inconsistent category data");
        }
        Set<Long> seen=new HashSet<>();
        List<CartLine> out=new ArrayList<>();
        Instant now=clock.instant();
        for (CartRow row:snapshot.rows()) {
            if (row==null || row.userId()!=trustedUserId || row.variantId()<=0 || row.quantity()<=0
                    || !seen.add(row.variantId()))
                throw new IllegalStateException("inconsistent cart ownership or quantity");
            boolean visible="ACTIVE".equals(row.variantStatus()) && "ACTIVE".equals(row.productStatus())
                    && row.productId()!=null && row.productId()>0 && hasVisibleAncestry(row.categoryId(),cats);
            // Do not leak an inactive SKU's price or details, but retain its cart line.
            String price=visible ? previewPrice(row,now) : null;
            boolean stockValid=row.onHand()!=null && row.reserved()!=null
                    && row.onHand()>=0 && row.reserved()>=0
                    && ((long)row.onHand()-row.reserved())>=row.quantity();
            out.add(new CartLine(Long.toString(row.variantId()),row.quantity(),price,visible && stockValid));
        }
        out.sort(Comparator.comparingLong(it->Long.parseLong(it.variantId())));
        return new CartData(out,true,now.toString());
    }
    private static boolean hasVisibleAncestry(Long child, Map<Long, CategoryRow> cats) {
        if (child==null || child<=0) return false;
        Set<Long> visited=new HashSet<>();
        Long current=child;
        while (current!=null) {
            if (!visited.add(current)) return false; // cycle: hide, not expose.
            CategoryRow c=cats.get(current);
            if (c==null || !"ACTIVE".equals(c.status())) return false;
            current=c.parentId();
        }
        return true;
    }
    private static String previewPrice(CartRow row, Instant now) {
        if (row.price()==null || row.price().signum()<0)
            throw new IllegalStateException("invalid money");
        BigDecimal amount=row.price();
        if (row.salePrice()!=null && row.salePrice().signum()>=0
                && row.salePrice().compareTo(row.price())<=0
                && row.saleStartAt()!=null && row.saleEndAt()!=null
                && !row.saleEndAt().isBefore(row.saleStartAt())) {
            Instant start=row.saleStartAt().toInstant(ZoneOffset.UTC);
            Instant end=row.saleEndAt().toInstant(ZoneOffset.UTC);
            if (!now.isBefore(start) && !now.isAfter(end)) amount=row.salePrice();
        }
        try { return amount.setScale(2,RoundingMode.UNNECESSARY).toPlainString(); }
        catch (ArithmeticException e) { throw new IllegalStateException("invalid price scale",e); }
    }
}
