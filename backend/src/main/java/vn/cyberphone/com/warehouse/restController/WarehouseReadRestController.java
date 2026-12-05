package cyberphone.com.warehouse.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.security.integration.AccessRequestGate;
import cyberphone.com.warehouse.service.WarehouseReadOnlyCandidateService;
import org.springframework.web.bind.annotation.*;

/** Strict GET-only Warehouse surface. Does not authorize inventory/receipt writes (G3 PENDING). */
@RestController
public class WarehouseReadRestController {
    private final RequestAccess access;private final WarehouseReadOnlyCandidateService warehouse;
    public WarehouseReadRestController(RequestAccess access,WarehouseReadOnlyCandidateService warehouse) {
        this.access=access;this.warehouse=warehouse;
    }
    private AccessRequestGate.Principal check(String token,int page,int size) {
        AccessRequestGate.Principal principal=access.requirePrincipal(token,"ADMIN","MANAGER","WAREHOUSE");
        access.requirePermission(token,"WAREHOUSE_VIEW");
        if(page<1||page>10000||size<1||size>50)
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
        return principal;
    }
    @GetMapping("/api/v1/warehouse/suppliers")
    public Envelope<?> suppliers(@RequestHeader(value="Authorization",required=false)String token,
            @RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size) {
        return new Envelope<>(warehouse.suppliers(check(token,page,size),page,size));
    }
    @GetMapping("/api/v1/warehouse/receipts")
    public Envelope<?> receipts(@RequestHeader(value="Authorization",required=false)String token,
            @RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size) {
        return new Envelope<>(warehouse.receipts(check(token,page,size),page,size));
    }
    @GetMapping("/api/v1/warehouse/devices")
    public Envelope<?> devices(@RequestHeader(value="Authorization",required=false)String token,
            @RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size) {
        return new Envelope<>(warehouse.devices(check(token,page,size),page,size));
    }
    @GetMapping("/api/v1/warehouse/inventory")
    public Envelope<?> inventory(@RequestHeader(value="Authorization",required=false)String token,
            @RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size) {
        return new Envelope<>(warehouse.inventory(check(token,page,size),page,size));
    }
}
