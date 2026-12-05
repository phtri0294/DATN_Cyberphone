package cyberphone.com.order.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.order.service.FulfillmentTransitionService;
import org.springframework.web.bind.annotation.*;

@RestController
public class FulfillmentTransitionRestController {
    private final RequestAccess access;
    private final FulfillmentTransitionService fulfillment;
    public FulfillmentTransitionRestController(RequestAccess access,
            FulfillmentTransitionService fulfillment) {
        this.access = access; this.fulfillment = fulfillment;
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/prepare")
    public Envelope<FulfillmentTransitionService.Progress> prepare(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id, @RequestBody FulfillmentTransitionService.PrepareInput input) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.prepare(id, actor, input));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/ready-for-pickup")
    public Envelope<FulfillmentTransitionService.Progress> readyForPickup(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.readyForPickup(id, actor));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/pickup-handover")
    public Envelope<FulfillmentTransitionService.Progress> pickupHandover(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.pickupHandover(id, actor));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/handover")
    public Envelope<FulfillmentTransitionService.Progress> deliveryHandover(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.deliveryHandover(id, actor));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/confirm-delivery")
    public Envelope<FulfillmentTransitionService.Progress> confirmDelivery(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.confirmDelivery(id, actor));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/mark-delivery-failed")
    public Envelope<FulfillmentTransitionService.Progress> markDeliveryFailed(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id, @RequestBody FulfillmentTransitionService.FailureInput input) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.markDeliveryFailed(id, actor, input));
    }

    @PostMapping("/api/v1/fulfillment/orders/{id}/receive-failed-shipment")
    public Envelope<FulfillmentTransitionService.Progress> receiveFailedShipment(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id, @RequestBody(required=false) FulfillmentTransitionService.FailureInput input) {
        long actor = access.requirePermission(token, "ORDER_MANAGE");
        return new Envelope<>(fulfillment.receiveFailedShipment(id, actor,
                input == null ? null : input.reason()));
    }
}
