package cyberphone.com.warehouse.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.warehouse.service.WarehouseDraftService;
import cyberphone.com.warehouse.service.WarehouseDraftService.*;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** CODE0075 draft operations: current RBAC plus default-off Warehouse G3 write flag. */
@RestController
public class WarehouseDraftRestController {
    private final RequestAccess access;private final WarehouseDraftService drafts;
    public WarehouseDraftRestController(RequestAccess access,WarehouseDraftService drafts) {
        this.access=access;this.drafts=drafts;
    }
    @PostMapping("/api/v1/warehouse/suppliers")
    public ResponseEntity<?> supplier(@RequestHeader(value="Authorization",required=false)String token,
            @RequestBody SupplierInput input) {
        access.requirePermission(token,"WAREHOUSE_MANAGE");
        return ResponseEntity.status(201).body(new Envelope<>(drafts.createSupplier(input)));
    }
    @PostMapping("/api/v1/warehouse/receipts")
    public ResponseEntity<?> createReceipt(@RequestHeader(value="Authorization",required=false)String token,
            @RequestBody ReceiptInput input) {
        long userId=access.requirePermission(token,"WAREHOUSE_MANAGE");
        return ResponseEntity.status(201).body(new Envelope<>(drafts.createReceipt(userId,input)));
    }
    @PostMapping("/api/v1/warehouse/receipts/{id}/cancel-draft")
    public Envelope<?> cancel(@RequestHeader(value="Authorization",required=false)String token,@PathVariable("id") long id) {
        access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(drafts.cancelDraft(id));
    }
    @PutMapping("/api/v1/warehouse/receipts/{id}/items")
    public Envelope<?> items(@RequestHeader(value="Authorization",required=false)String token,@PathVariable("id") long id,
            @RequestBody List<ItemInput> input) {
        access.requirePermission(token,"WAREHOUSE_MANAGE");
        return new Envelope<>(drafts.replaceItems(id,input));
    }
}
