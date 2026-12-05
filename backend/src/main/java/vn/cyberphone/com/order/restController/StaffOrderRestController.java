package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.StaffOrderReadService;
import cyberphone.com.order.service.StaffOrderReadService.OrderData;
import org.springframework.web.bind.annotation.*;

/** B07 staff order read. Data access requires current role in the database. */
@RestController
@RequestMapping("/api/v1/staff/orders")
public class StaffOrderRestController {
    private final RequestAccess access;private final StaffOrderReadService orders;
    public StaffOrderRestController(RequestAccess access,StaffOrderReadService orders){this.access=access;this.orders=orders;}
    @GetMapping
    public Envelope<?> list(@RequestHeader(value="Authorization",required=false)String header,
            @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size) {
        access.requirePermission(header,"ORDER_VIEW");return new Envelope<>(orders.list(page,size));
    }
    @GetMapping("/{id}")
    public Envelope<OrderData> one(@RequestHeader(value="Authorization",required=false)String header,
            @PathVariable long id) {
        access.requirePermission(header,"ORDER_VIEW");return new Envelope<>(orders.one(id));
    }
}
