package cyberphone.com.account.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.CustomerSearchService;
import cyberphone.com.common.dto.Envelope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomerSearchRestController {
    private final RequestAccess access;
    private final CustomerSearchService customers;

    public CustomerSearchRestController(RequestAccess access, CustomerSearchService customers) {
        this.access = access;
        this.customers = customers;
    }

    @GetMapping("/api/v1/management/customers")
    public Envelope<CustomerSearchService.CustomerPage> search(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam("q") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        access.requirePermission(token, "CUSTOMER_VIEW");
        return new Envelope<>(customers.search(q, page, size));
    }
}
