package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.BankTransferReportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BankTransferReportRestController {
    private final RequestAccess access;
    private final BankTransferReportService payments;
    private final boolean enabled;

    public BankTransferReportRestController(RequestAccess access,
            BankTransferReportService payments,
            @Value("${cyberphone.sprint4.payment-report-enabled:false}") boolean enabled) {
        this.access = access;
        this.payments = payments;
        this.enabled = enabled;
    }

    @PostMapping("/api/v1/me/orders/{orderId}/report-bank-transfer")
    public Envelope<BankTransferReportService.ReportedOrder> report(
            @RequestHeader(value = "Authorization", required = false) String token,
            @PathVariable long orderId) {
        long actor = access.require(token, "CUSTOMER");
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Bank transfer reporting is disabled pending contract and integration review");
        return new Envelope<>(payments.report(actor, orderId));
    }

    @GetMapping("/api/v1/payments/reconciliation-queue")
    public Envelope<BankTransferReportService.QueuePage> queue(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        access.requirePermission(token, "PAYMENT_VIEW");
        return new Envelope<>(payments.reconciliationQueue(page, size));
    }
}
