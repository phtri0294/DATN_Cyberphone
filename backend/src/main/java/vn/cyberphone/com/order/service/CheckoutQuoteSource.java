package cyberphone.com.order.service;

import java.util.List;
import java.util.Objects;
import cyberphone.com.order.dto.CheckoutCouponSnapshot;
import cyberphone.com.order.dto.CheckoutPricedSku;

/** INTERNAL price/coupon lookup. Invoke exclusively inside a FUTURE outer atomic writer
 * transaction while AppUser, cart and inventory are already protected by the writer.
 * NEVER call this after CheckoutSubmissionGuard.inspectLocked() has returned, since
 * its independent transaction has released locks. Not an HTTP service.
 */
public interface CheckoutQuoteSource {
    record Inputs(List<CheckoutPricedSku> skus, CheckoutCouponSnapshot coupon) {
        public Inputs { skus=List.copyOf(Objects.requireNonNull(skus)); }
    }
    Inputs readLockedSortedVariants(List<Long> sortedUniqueVariantIds, String couponCode);
}
