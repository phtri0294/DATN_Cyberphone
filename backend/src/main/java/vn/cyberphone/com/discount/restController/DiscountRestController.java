package cyberphone.com.discount.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.discount.service.DiscountFormPolicy;
import cyberphone.com.discount.service.DiscountService;
import cyberphone.com.discount.service.DiscountService.*;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** CODE0074 B06, server-side authorization required for all management mutations. */
@RestController
public class DiscountRestController {
    public record ValidationInput(String code,BigDecimal merchandiseAmount) {}
    private final RequestAccess access;private final DiscountService discounts;
    public DiscountRestController(RequestAccess access,DiscountService discounts){this.access=access;this.discounts=discounts;}
    @PostMapping("/api/v1/discounts/validate")
    public Envelope<CouponCheck> validate(@RequestHeader(value="Authorization",required=false)String header,
            @RequestBody ValidationInput input){
        access.require(header,"CUSTOMER","ADMIN","MANAGER");
        if(input==null)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
        return new Envelope<>(discounts.validate(input.code(),input.merchandiseAmount()));
    }
    @GetMapping("/api/v1/management/discounts")
    public Envelope<?> list(@RequestHeader(value="Authorization",required=false)String header,
            @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){
        access.requirePermission(header,"DISCOUNT_MANAGE");return new Envelope<>(discounts.list(page,size));
    }
    @PostMapping("/api/v1/management/discounts")
    public ResponseEntity<?> create(@RequestHeader(value="Authorization",required=false)String header,
            @RequestBody DiscountFormPolicy.Input input){
        access.requirePermission(header,"DISCOUNT_MANAGE");
        return ResponseEntity.status(201).body(new Envelope<>(discounts.create(input)));
    }
    @PatchMapping("/api/v1/management/discounts/{id}")
    public Envelope<DiscountData> update(@RequestHeader(value="Authorization",required=false)String header,
            @PathVariable long id,@RequestBody DiscountFormPolicy.Input input){
        access.requirePermission(header,"DISCOUNT_MANAGE");return new Envelope<>(discounts.update(id,input));
    }
}
