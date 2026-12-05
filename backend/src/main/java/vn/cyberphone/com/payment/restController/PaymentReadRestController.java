package cyberphone.com.payment.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.payment.service.PaymentReadService;
import org.springframework.web.bind.annotation.*;

@RestController
public class PaymentReadRestController {
    private final RequestAccess access;
    private final PaymentReadService payments;

    public PaymentReadRestController(RequestAccess access, PaymentReadService payments) {
        this.access = access;
        this.payments = payments;
    }

    @GetMapping("/api/v1/orders/{orderId}/payments")
    public Envelope<PaymentReadService.PaymentPage> forOrder(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long orderId, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) {
        access.requirePermission(token, "PAYMENT_VIEW");
        return new Envelope<>(payments.forOrder(orderId, page, size));
    }

    @GetMapping("/api/v1/payments/{paymentId}")
    public Envelope<PaymentReadService.PaymentRow> one(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long paymentId) {
        access.requirePermission(token, "PAYMENT_VIEW");
        return new Envelope<>(payments.one(paymentId));
    }
}
