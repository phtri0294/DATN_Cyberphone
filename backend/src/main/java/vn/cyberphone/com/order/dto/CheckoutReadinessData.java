package cyberphone.com.order.dto;

import java.util.List;
import java.util.Objects;

/**
 * CHECKOUT CODE0031 READ-ONLY CANDIDATE.
 * Totals exclude coupon, taxes, fulfillment and shipping. Stock is NEVER held.
 * 'readyForFinalValidation' only means preliminary local checks passed; it is
 * NOT permission to place an order or an amount to charge a payment provider.
 */
public record CheckoutReadinessData(List<CheckoutReadinessLine> lines,
                                    String advisoryMerchandiseSubtotal,
                                    boolean readyForFinalValidation,
                                    List<String> blockers, String observedAt,
                                    boolean stockNotReserved, boolean orderNotCreated) {
    public CheckoutReadinessData {
        lines=List.copyOf(Objects.requireNonNull(lines,"lines"));
        blockers=List.copyOf(Objects.requireNonNull(blockers,"blockers"));
        Objects.requireNonNull(observedAt,"observedAt");
        if (!stockNotReserved || !orderNotCreated)
            throw new IllegalArgumentException("readiness never reserves stock or creates order");
        if (readyForFinalValidation != (blockers.isEmpty() && !lines.isEmpty()
                && advisoryMerchandiseSubtotal != null))
            throw new IllegalArgumentException("inconsistent readiness response");
        if (!readyForFinalValidation && advisoryMerchandiseSubtotal != null)
            throw new IllegalArgumentException("blocked snapshot has no valid payable total");
    }
}
