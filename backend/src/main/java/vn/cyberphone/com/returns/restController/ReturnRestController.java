package cyberphone.com.returns.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.returns.service.ReturnService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReturnRestController {
    private final RequestAccess access;
    private final ReturnService returns;

    public ReturnRestController(RequestAccess access, ReturnService returns) {
        this.access = access; this.returns = returns;
    }

    @GetMapping("/api/v1/staff/returns")
    public Envelope<ReturnService.Page> list(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        access.requirePermission(token, "ORDER_VIEW");
        return new Envelope<>(returns.list(page, size));
    }

    @PostMapping("/api/v1/staff/returns")
    public ResponseEntity<Envelope<ReturnService.Summary>> create(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestBody ReturnService.Create input) {
        return ResponseEntity.status(201).body(new Envelope<>(returns.create(access.requirePermission(token, "ORDER_MANAGE"), input)));
    }

    @GetMapping("/api/v1/staff/returns/{id}")
    public Envelope<ReturnService.Detail> detail(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long id) {
        access.requirePermission(token, "ORDER_VIEW");
        return new Envelope<>(returns.detail(id));
    }

    @PutMapping("/api/v1/warehouse/returns/{id}/inspections/{orderItemId}")
    public Envelope<ReturnService.InspectionView> inspect(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id, @PathVariable long orderItemId,
            @RequestBody ReturnService.InspectionInput input) {
        return new Envelope<>(returns.inspect(access.requirePermission(token, "WAREHOUSE_MANAGE"), id, orderItemId, input));
    }

    @PostMapping("/api/v1/warehouse/returns/{id}/finish-inspection")
    public Envelope<ReturnService.Summary> finishInspection(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long id) {
        return new Envelope<>(returns.finishInspection(access.requirePermission(token, "WAREHOUSE_MANAGE"), id));
    }
}
