package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.CancelOrderService;
import org.springframework.web.bind.annotation.*;

@RestController
public class CancelOrderRestController {
    public record CancelRequest(String reason) {}

    private final RequestAccess access;
    private final CancelOrderService orders;

    public CancelOrderRestController(RequestAccess access, CancelOrderService orders) {
        this.access = access;
        this.orders = orders;
    }

    @PostMapping("/api/v1/me/orders/{orderId}/cancel")
    public Envelope<?> cancelSelf(@RequestHeader(value="Authorization", required=false) String token,
            @PathVariable("orderId") long id, @RequestBody CancelRequest request) {
        long actor = access.require(token, "CUSTOMER");
        return new Envelope<>(orders.cancel(id, actor, true, request.reason()));
    }

    @PostMapping("/api/v1/staff/orders/{id}/cancel")
    public Envelope<?> cancelStaff(@RequestHeader(value="Authorization", required=false) String token,
            @PathVariable("id") long id, @RequestBody CancelRequest request) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(orders.cancel(id, actor, false, request.reason()));
    }
}
