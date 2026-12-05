package cyberphone.com.warehouse.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.warehouse.service.WarehouseDetailReadService;
import org.springframework.web.bind.annotation.*;

/** CODE0075: authenticated, current-role checked Warehouse history & receipt detail. */
@RestController
public class WarehouseDetailReadRestController {
    private final RequestAccess access;
    private final WarehouseDetailReadService details;
    public WarehouseDetailReadRestController(RequestAccess access,WarehouseDetailReadService details) {
        this.access=access;this.details=details;
    }
    private void requireWarehouse(String header) {access.require(header,"ADMIN","MANAGER","WAREHOUSE");access.requirePermission(header,"WAREHOUSE_VIEW");}
    @GetMapping("/api/v1/warehouse/devices/{id}/history")
    public Envelope<?> history(@RequestHeader(value="Authorization",required=false)String header,
            @PathVariable("id") long id,@RequestParam(value="page",defaultValue="1") int page,
            @RequestParam(value="size",defaultValue="20") int size) {
        requireWarehouse(header);
        return new Envelope<>(details.deviceHistory(id,page,size));
    }
    @GetMapping("/api/v1/warehouse/inventory/movements")
    public Envelope<?> movements(@RequestHeader(value="Authorization",required=false)String header,
            @RequestParam(value="page",defaultValue="1") int page,@RequestParam(value="size",defaultValue="20") int size,
            @RequestParam(value="variantId",required=false) Long variantId) {
        requireWarehouse(header);
        return new Envelope<>(details.movementPage(page,size,variantId));
    }
    @GetMapping("/api/v1/warehouse/receipts/{id}")
    public Envelope<?> receipt(@RequestHeader(value="Authorization",required=false)String header,
            @PathVariable("id") long id) {
        requireWarehouse(header);
        return new Envelope<>(details.receipt(id));
    }
}
