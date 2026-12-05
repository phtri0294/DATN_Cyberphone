package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.dto.CheckoutReadinessData;
import cyberphone.com.order.service.SelfCheckoutReadinessService;
import org.springframework.web.bind.annotation.*;

/** Preview is advisory only: no totals to charge, no stock reservation, no order writer. */
@RestController
public class CheckoutPreviewRestController {
    private final RequestAccess access;private final SelfCheckoutReadinessService preview;
    public CheckoutPreviewRestController(RequestAccess access,SelfCheckoutReadinessService preview){
        this.access=access;this.preview=preview;
    }
    @PostMapping("/api/v1/checkout/preview")
    public Envelope<CheckoutReadinessData> preview(
            @RequestHeader(value="Authorization",required=false)String authorization) {
        return new Envelope<>(preview.inspectForVerifiedSelf(access.requirePrincipal(authorization,"CUSTOMER")));
    }
}
