package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.PosOrderService;
import cyberphone.com.order.service.PosOrderService.PosInput;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** CODE0078 POS writer candidate; flag-off by default until approved SQL integration. */
@RestController
public class PosPendingRestController {
    private final RequestAccess access;private final PosOrderService pos;
    public PosPendingRestController(RequestAccess access,PosOrderService pos) {this.access=access;this.pos=pos;}
    @PostMapping("/api/v1/pos/orders")
    public ResponseEntity<?> create(@RequestHeader(value="Authorization",required=false)String token,
            @RequestBody PosInput input) {
        long actor=access.requirePermission(token,"ORDER_MANAGE");
        var output=pos.create(actor,input);
        return ResponseEntity.status(output.replayed()?200:201).body(new Envelope<>(output));
    }
}
