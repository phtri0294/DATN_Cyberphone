package cyberphone.com.order.dto;

/** Minimal owner-scoped replay snapshot, INTERNAL only; no HTTP exposure. */
public record CheckoutReplayData(long orderId, String orderCode, String orderStatus,
        String paymentStatus, String fulfillmentStatus) {
    public CheckoutReplayData {
        if (orderId<=0 || orderCode==null || orderCode.isBlank() || orderCode.length()>50
                || orderStatus==null || orderStatus.isBlank()
                || paymentStatus==null || paymentStatus.isBlank()
                || fulfillmentStatus==null || fulfillmentStatus.isBlank())
            throw new IllegalArgumentException("invalid stored order projection");
    }
}
