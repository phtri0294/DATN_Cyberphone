package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.SelfOrderReadService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/orders")
public class SelfOrderReadRestController {
    private final RequestAccess access;
    private final SelfOrderReadService orders;

    public SelfOrderReadRestController(RequestAccess access, SelfOrderReadService orders) {
        this.access = access;
        this.orders = orders;
    }

    @GetMapping
    public Envelope<SelfOrderReadService.OrderPage> list(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestParam(value="page", defaultValue="0") int page,
            @RequestParam(value="size", defaultValue="20") int size) {
        return new Envelope<>(orders.list(access.require(token, "CUSTOMER"), page, size));
    }

    @GetMapping("/{orderId}")
    public Envelope<SelfOrderReadService.Detail> detail(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable("orderId") long id) {
        return new Envelope<>(orders.detail(access.require(token, "CUSTOMER"), id));
    }
}
