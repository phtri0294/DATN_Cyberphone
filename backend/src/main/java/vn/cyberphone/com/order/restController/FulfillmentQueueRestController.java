package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.FulfillmentQueueService;
import org.springframework.web.bind.annotation.*;

@RestController
public class FulfillmentQueueRestController {
    private final RequestAccess access;
    private final FulfillmentQueueService queue;
    public FulfillmentQueueRestController(RequestAccess access, FulfillmentQueueService queue) {
        this.access = access; this.queue = queue;
    }

    @GetMapping("/api/v1/fulfillment/queues")
    public Envelope<FulfillmentQueueService.Queue> list(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(required=false) String status) {
        access.requirePermission(token, "ORDER_VIEW");
        return new Envelope<>(queue.list(page, size, status));
    }
}
