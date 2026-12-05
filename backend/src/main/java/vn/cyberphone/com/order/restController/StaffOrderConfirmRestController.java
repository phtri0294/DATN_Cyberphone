package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.StaffOrderConfirmService;
import org.springframework.web.bind.annotation.*;

/** #40 opt-in and current-role checked. */
@RestController
public class StaffOrderConfirmRestController {
    private final RequestAccess access;private final StaffOrderConfirmService service;
    public StaffOrderConfirmRestController(RequestAccess access,StaffOrderConfirmService service) {
        this.access=access;this.service=service;
    }
    @PostMapping("/api/v1/staff/orders/{id}/confirm")
    public Envelope<?> confirm(@RequestHeader(value="Authorization",required=false)String token,@PathVariable("id") long id) {
        access.requirePermission(token,"ORDER_MANAGE");
        return new Envelope<>(service.confirm(id));
    }
}
