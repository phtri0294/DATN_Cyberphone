package cyberphone.com.warehouse.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.warehouse.service.WarehouseTransitionService;
import cyberphone.com.warehouse.service.WarehouseTransitionService.*;
import org.springframework.web.bind.annotation.*;

/** CODE0078 real transactional source candidates, disabled until G3+SQL approval. */
@RestController
public class WarehouseG3PendingRestController {
    private final RequestAccess access;
    private final WarehouseTransitionService service;
    public WarehouseG3PendingRestController(RequestAccess access,WarehouseTransitionService service) {
        this.access=access;this.service=service;
    }
    @PostMapping("/api/v1/warehouse/orders/{orderId}/assign-imei")
    public Envelope<?> assign(@RequestHeader(value="Authorization",required=false)String token,
            @PathVariable("orderId") long orderId,@RequestBody AssignInput input) {
        long actor=access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(service.assignImeis(actor,orderId,input));
    }
    @PostMapping("/api/v1/warehouse/receipts/{id}/confirm")
    public Envelope<?> confirm(@RequestHeader(value="Authorization",required=false)String token,@PathVariable("id") long id) {
        long actor=access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(service.confirm(actor,id));
    }
    @PutMapping("/api/v1/warehouse/receipts/{id}/items/{itemId}/imeis")
    public Envelope<?> imeis(@RequestHeader(value="Authorization",required=false)String token,
            @PathVariable("id") long id,@PathVariable("itemId") long itemId,@RequestBody ImeiInput input) {
        long actor=access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(service.bindImeis(actor,id,itemId,input));
    }
    @PostMapping("/api/v1/warehouse/receipts/{id}/void")
    public Envelope<?> voidReceipt(@RequestHeader(value="Authorization",required=false)String token,
            @PathVariable("id") long id,@RequestBody VoidInput input) {
        access.require(token,"ADMIN","MANAGER"); // separation of duties vs warehouse worker
        long actor=access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(service.voidConfirmed(actor,id,input));
    }
}
