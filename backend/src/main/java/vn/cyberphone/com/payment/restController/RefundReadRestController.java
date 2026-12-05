package cyberphone.com.payment.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.payment.service.RefundReadService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RefundReadRestController {
    private final RequestAccess access;
    private final RefundReadService refunds;

    public RefundReadRestController(RequestAccess access, RefundReadService refunds) {
        this.access = access;
        this.refunds = refunds;
    }

    @GetMapping("/api/v1/staff/refunds")
    public Envelope<RefundReadService.RefundPage> list(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        access.requirePermission(token, "PAYMENT_VIEW");
        return new Envelope<>(refunds.list(page, size));
    }

    @GetMapping("/api/v1/staff/refunds/{id}")
    public Envelope<RefundReadService.RefundItem> one(
            @RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable long id) {
        access.requirePermission(token, "PAYMENT_VIEW");
        return new Envelope<>(refunds.one(id));
    }
}
