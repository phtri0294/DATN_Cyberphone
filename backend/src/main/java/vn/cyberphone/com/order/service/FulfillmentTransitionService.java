package cyberphone.com.order.service;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.OrderItemRepository;
import cyberphone.com.order.repository.SalesOrderRepository;
import cyberphone.com.returns.entity.ReturnInspection;
import cyberphone.com.returns.repository.ReturnInspectionRepository;
import cyberphone.com.returns.service.ReturnInspectionIdAllocator;
import cyberphone.com.warehouse.entity.DeviceUnit;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.warehouse.entity.InventoryMovement;
import cyberphone.com.warehouse.service.InventoryReservationTransitionPolicy;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** First fulfillment transitions. Lock order is SalesOrder -> OrderItem -> InventoryBalance -> DeviceUnit. */
@Service
public class FulfillmentTransitionService {
    public record Assignment(long orderItemId, long deviceUnitId) {}
    public record PrepareInput(List<Assignment> assignments) {}
    public record FailureInput(String reason) {}
    public record Progress(String orderId, String fulfillmentStatus) {}

    private final SalesOrderRepository orders;
    private final OrderItemRepository items;
    private final EntityManager em;
    private final ReturnInspectionRepository inspections;
    private final ReturnInspectionIdAllocator inspectionIds;
    private final boolean enabled;

    public FulfillmentTransitionService(SalesOrderRepository orders, OrderItemRepository items,
            EntityManager em, ReturnInspectionRepository inspections, ReturnInspectionIdAllocator inspectionIds,
            @Value("${cyberphone.sprint4.fulfillment-writes-enabled:false}") boolean enabled) {
        this.orders = orders; this.items = items; this.em = em; this.inspections = inspections;
        this.inspectionIds = inspectionIds; this.enabled = enabled;
    }

    @Transactional
    public Progress prepare(long orderId, long actor, PrepareInput input) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!"CONFIRMED".equals(order.getOrderStatus()) ||
                !"NOT_STARTED".equals(order.getFulfillmentStatus()) &&
                !"PREPARING".equals(order.getFulfillmentStatus())) conflict("order is not ready for preparation");
        if (!"COD".equals(order.getPaymentMethod()) && !"PAID".equals(order.getPaymentStatus()))
            conflict("prepaid order must be verified before preparation");
        if (input == null || input.assignments() == null) invalid("assignments are required");

        List<OrderItem> lines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) conflict("order has no items");
        Map<Long, Long> requested = new HashMap<>();
        Set<Long> deviceIds = new TreeSet<>();
        for (Assignment assignment : input.assignments()) {
            if (assignment == null || assignment.orderItemId() <= 0 || assignment.deviceUnitId() <= 0
                    || requested.putIfAbsent(assignment.orderItemId(), assignment.deviceUnitId()) != null
                    || !deviceIds.add(assignment.deviceUnitId())) invalid("invalid or duplicate assignment");
        }

        Map<Long, OrderItem> lineById = new HashMap<>();
        Map<Long, String> typeByLine = new HashMap<>();
        Map<Long, Integer> demandByVariant = new TreeMap<>();
        for (OrderItem line : lines) {
            lineById.put(line.getId(), line);
            ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
            Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
            if (product == null) conflict("order item catalog reference is missing");
            typeByLine.put(line.getId(), product.getProductType());
            if (!"ACTIVE".equals(line.getReservationStatus())) conflict("order item reservation is not active");
            if (line.getVariantId() == null || line.getQuantity() == null
                    || line.getQuantity() < 1 || line.getQuantity() > 20)
                conflict("order item reservation snapshot is invalid");
            try {
                demandByVariant.put(line.getVariantId(), Math.addExact(
                        demandByVariant.getOrDefault(line.getVariantId(), 0), line.getQuantity()));
            } catch (ArithmeticException overflow) {
                conflict("reserved quantity exceeds supported range");
            }
        }
        Set<Long> expectedPhoneLines = new HashSet<>();
        for (OrderItem line : lines) if ("IPHONE".equals(typeByLine.get(line.getId()))) {
            if (line.getQuantity() == null || line.getQuantity() != 1) conflict("phone order line must represent one device");
            expectedPhoneLines.add(line.getId());
        } else if (!"ACCESSORY".equals(typeByLine.get(line.getId()))) {
            conflict("unsupported product type");
        }
        if (!expectedPhoneLines.equals(requested.keySet()))
            conflict("assign exactly one device to each phone line and none to accessories");

        for (var demand : demandByVariant.entrySet()) {
            InventoryBalance balance = em.find(InventoryBalance.class, demand.getKey(), LockModeType.PESSIMISTIC_WRITE);
            if (balance == null || balance.getOnHand() == null || balance.getReserved() == null
                    || balance.getOnHand() < balance.getReserved() || balance.getReserved() < demand.getValue())
                conflict("reserved stock no longer covers this order");
        }

        if ("PREPARING".equals(order.getFulfillmentStatus())) {
            for (var entry : requested.entrySet()) {
                OrderItem line = lineById.get(entry.getKey());
                if (!Objects.equals(line.getDeviceUnitId(), entry.getValue())
                        || !"ASSIGNED".equals(line.getAllocationStatus()))
                    conflict("preparation was already completed with different assignments");
            }
            for (Long deviceId : deviceIds) {
                DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
                OrderItem line = requested.entrySet().stream()
                        .filter(entry -> Objects.equals(entry.getValue(), deviceId))
                        .map(entry -> lineById.get(entry.getKey())).findFirst().orElse(null);
                if (device == null || line == null || !"ALLOCATED".equals(device.getStatus())
                        || !Objects.equals(device.getVariantId(), line.getVariantId()))
                    conflict("prepared IMEI is no longer allocated to its order line");
            }
            return progress(order);
        }

        Map<Long, DeviceUnit> devices = new HashMap<>();
        for (Long deviceId : deviceIds) {
            DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            if (device == null || !"AVAILABLE".equals(device.getStatus()))
                conflict("device is unavailable");
            if (items.existsByDeviceUnitIdAndAllocationStatusIn(deviceId, List.of("ASSIGNED", "HANDED_OVER")))
                conflict("device is allocated to another active order");
            devices.put(deviceId, device);
        }
        LocalDateTime now = LocalDateTime.now();
        for (var entry : requested.entrySet()) {
            OrderItem line = lineById.get(entry.getKey());
            DeviceUnit device = devices.get(entry.getValue());
            if (!Objects.equals(device.getVariantId(), line.getVariantId())) conflict("device SKU does not match order line");
            line.setDeviceUnitId(device.getId()); line.setAllocationStatus("ASSIGNED"); line.setAssignedAt(now);
            device.setStatus("ALLOCATED"); device.setUpdatedAt(now);
        }
        order.setFulfillmentStatus("PREPARING"); order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        return progress(order);
    }

    @Transactional
    public Progress readyForPickup(long orderId, long actor) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!"CONFIRMED".equals(order.getOrderStatus()) || !"PICKUP".equals(order.getFulfillmentMethod())
                || !("PREPARING".equals(order.getFulfillmentStatus())
                    || "READY_FOR_PICKUP".equals(order.getFulfillmentStatus())))
            conflict("order is not prepared for pickup");
        List<OrderItem> lines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) conflict("order has no items");
        Set<Long> deviceIds = new TreeSet<>();
        for (OrderItem line : lines) {
            ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
            Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
            if (product == null) conflict("order item catalog reference is missing");
            if (!"ACTIVE".equals(line.getReservationStatus())) conflict("reservation is not active");
            if ("IPHONE".equals(product.getProductType()) && (line.getDeviceUnitId() == null
                    || !"ASSIGNED".equals(line.getAllocationStatus()))) conflict("phone IMEI is not assigned");
            if ("IPHONE".equals(product.getProductType())) deviceIds.add(line.getDeviceUnitId());
            if ("ACCESSORY".equals(product.getProductType()) && line.getDeviceUnitId() != null)
                conflict("accessory cannot have an IMEI assignment");
            if (!"IPHONE".equals(product.getProductType()) && !"ACCESSORY".equals(product.getProductType()))
                conflict("unsupported product type");
        }
        for (Long deviceId : deviceIds) {
            DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            OrderItem line = lines.stream().filter(row -> Objects.equals(row.getDeviceUnitId(), deviceId))
                    .findFirst().orElseThrow();
            if (device == null || !"ALLOCATED".equals(device.getStatus())
                    || !Objects.equals(device.getVariantId(), line.getVariantId()))
                conflict("assigned IMEI is not available for this order item");
        }
        if ("READY_FOR_PICKUP".equals(order.getFulfillmentStatus())) return progress(order);
        LocalDateTime now = LocalDateTime.now();
        order.setFulfillmentStatus("READY_FOR_PICKUP"); order.setReadyForPickupAt(now);
        order.setPickupDueAt(now.plusDays(7)); order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        return progress(order);
    }

    @Transactional
    public Progress pickupHandover(long orderId, long actor) {
        return handover(orderId, actor, true);
    }

    @Transactional
    public Progress deliveryHandover(long orderId, long actor) {
        return handover(orderId, actor, false);
    }

    @Transactional
    public Progress confirmDelivery(long orderId, long actor) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if ("COMPLETED".equals(order.getOrderStatus()) && "DELIVERED".equals(order.getFulfillmentStatus())
                && "DELIVERY".equals(order.getFulfillmentMethod()) && "PAID".equals(order.getPaymentStatus()))
            return progress(order);
        if (!"CONFIRMED".equals(order.getOrderStatus()) || !"DELIVERY".equals(order.getFulfillmentMethod())
                || !"IN_TRANSIT".equals(order.getFulfillmentStatus()) || !"PAID".equals(order.getPaymentStatus()))
            conflict("delivery completion requires an in-transit order with verified payment");
        List<OrderItem> lines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) conflict("order has no items");
        Set<Long> deviceIds = new TreeSet<>();
        Map<Long, Long> expectedVariantByDevice = new HashMap<>();
        for (OrderItem line : lines) {
            ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
            Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
            if (product == null || !"CONSUMED".equals(line.getReservationStatus()))
                conflict("delivered order line is not in a valid handover state");
            if ("IPHONE".equals(product.getProductType())) {
                if (line.getDeviceUnitId() == null || !"HANDED_OVER".equals(line.getAllocationStatus()))
                    conflict("delivered phone has no handed-over IMEI");
                deviceIds.add(line.getDeviceUnitId());
                expectedVariantByDevice.put(line.getDeviceUnitId(), line.getVariantId());
            } else if (!"ACCESSORY".equals(product.getProductType()) || line.getDeviceUnitId() != null
                    || !"NOT_ASSIGNED".equals(line.getAllocationStatus())) {
                conflict("invalid delivered item type or IMEI");
            }
        }
        List<DeviceUnit> devices = new ArrayList<>();
        for (Long deviceId : deviceIds) {
            DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            if (device == null || !"IN_TRANSIT".equals(device.getStatus())
                    || !Objects.equals(device.getVariantId(), expectedVariantByDevice.get(deviceId)))
                conflict("device is not in transit");
            devices.add(device);
        }
        LocalDateTime now = LocalDateTime.now();
        for (DeviceUnit device : devices) { device.setStatus("SOLD"); device.setUpdatedAt(now); }
        order.setFulfillmentStatus("DELIVERED"); order.setOrderStatus("COMPLETED");
        order.setDeliveredAt(now); order.setCustomerReceivedAt(now); order.setCompletedAt(now); order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        return progress(order);
    }

    @Transactional
    public Progress markDeliveryFailed(long orderId, long actor, FailureInput input) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (input == null || input.reason() == null || input.reason().isBlank()
                || input.reason().strip().length() > 500
                || input.reason().chars().anyMatch(Character::isISOControl)) invalid("failure reason is required");
        if ("DELIVERY_FAILED".equals(order.getFulfillmentStatus())) {
            if ("CONFIRMED".equals(order.getOrderStatus()) && "DELIVERY".equals(order.getFulfillmentMethod()))
                return progress(order);
            conflict("failed-delivery state does not match a confirmed delivery order");
        }
        if (!"CONFIRMED".equals(order.getOrderStatus()) || !"DELIVERY".equals(order.getFulfillmentMethod())
                || !"IN_TRANSIT".equals(order.getFulfillmentStatus()))
            conflict("only an in-transit delivery can be marked failed");
        LocalDateTime now = LocalDateTime.now();
        order.setFulfillmentStatus("DELIVERY_FAILED"); order.setDeliveryFailedAt(now);
        order.setDeliveryFailureReason(input.reason().strip()); order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        return progress(order);
    }

    @Transactional
    public Progress receiveFailedShipment(long orderId, long actor, String note) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if ("RETURN_RECEIVED".equals(order.getFulfillmentStatus())) {
            if ("CONFIRMED".equals(order.getOrderStatus()) && "DELIVERY".equals(order.getFulfillmentMethod()))
                return progress(order);
            conflict("received-return state does not match a confirmed delivery order");
        }
        if (!"CONFIRMED".equals(order.getOrderStatus()) || !"DELIVERY".equals(order.getFulfillmentMethod())
                || !"DELIVERY_FAILED".equals(order.getFulfillmentStatus()))
            conflict("only a failed delivery can be received for inspection");
        if (note != null && (note.length() > 1000 || note.chars().anyMatch(Character::isISOControl)))
            invalid("invalid receipt note");

        List<OrderItem> lines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) conflict("order has no items");
        List<Long> itemIds = lines.stream().map(OrderItem::getId).toList();
        Map<Long, ReturnInspection> existing = new HashMap<>();
        for (ReturnInspection inspection : inspections.findAllByOrderItemIdInAndInspectionSource(
                itemIds, "DELIVERY_FAILURE")) existing.put(inspection.getOrderItemId(), inspection);

        Set<Long> deviceIds = new TreeSet<>();
        for (OrderItem line : lines) if (line.getDeviceUnitId() != null) deviceIds.add(line.getDeviceUnitId());
        Map<Long, DeviceUnit> devices = new HashMap<>();
        for (Long deviceId : deviceIds) {
            DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            if (device == null || !"IN_TRANSIT".equals(device.getStatus()))
                conflict("returned device is not in transit");
            devices.put(deviceId, device);
        }

        LocalDateTime now = LocalDateTime.now();
        for (OrderItem line : lines) {
            if (!"CONSUMED".equals(line.getReservationStatus())
                    || !"HANDED_OVER".equals(line.getAllocationStatus()) && line.getDeviceUnitId() != null)
                conflict("failed-delivery item is not in a handover state");
            ReturnInspection prior = existing.get(line.getId());
            if (prior != null) {
                if (!Objects.equals(prior.getDeviceUnitId(), line.getDeviceUnitId())
                        || !Objects.equals(prior.getReceivedQuantity(), line.getQuantity()))
                    conflict("prior failed-delivery receipt does not match item");
                continue;
            }
            ReturnInspection inspection = ReturnInspection.create(inspectionIds.next(), "DELIVERY_FAILURE",
                    null, line.getId(), line.getDeviceUnitId(), line.getQuantity(), 0,
                    "PENDING", null, actor, null, null,
                    note == null || note.isBlank() ? null : note.strip(), now);
            em.persist(inspection);
            line.setReturnedAt(now);
            if (line.getDeviceUnitId() != null) {
                line.setAllocationStatus("RETURNED");
                DeviceUnit device = devices.get(line.getDeviceUnitId());
                device.setStatus("RETURN_PENDING_CHECK"); device.setUpdatedAt(now);
            }
        }
        order.setFulfillmentStatus("RETURN_RECEIVED"); order.setShipmentReturnedAt(now); order.setUpdatedAt(now);
        orders.saveAndFlush(order);
        em.flush();
        return progress(order);
    }

    private Progress handover(long orderId, long actor, boolean pickup) {
        requireEnabled();
        SalesOrder order = lockOrder(orderId);
        if (actor <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String method = pickup ? "PICKUP" : "DELIVERY";
        String requiredStatus = pickup ? "READY_FOR_PICKUP" : "PREPARING";
        if (pickup && "COMPLETED".equals(order.getOrderStatus()) && "DELIVERED".equals(order.getFulfillmentStatus())
                && "PICKUP".equals(order.getFulfillmentMethod()) && "PAID".equals(order.getPaymentStatus()))
            return progress(order);
        if (!pickup && "IN_TRANSIT".equals(order.getFulfillmentStatus())) {
            if ("CONFIRMED".equals(order.getOrderStatus()) && "DELIVERY".equals(order.getFulfillmentMethod())
                    && ("COD".equals(order.getPaymentMethod()) || "PAID".equals(order.getPaymentStatus())))
                return progress(order);
            conflict("in-transit state does not match a confirmed delivery order");
        }
        if (!"CONFIRMED".equals(order.getOrderStatus()) || !method.equals(order.getFulfillmentMethod())
                || !requiredStatus.equals(order.getFulfillmentStatus()))
            conflict("order is not ready for the requested handover");
        if (pickup && !"PAID".equals(order.getPaymentStatus()))
            conflict("pickup requires verified payment");
        if (!pickup && !"COD".equals(order.getPaymentMethod()) && !"PAID".equals(order.getPaymentStatus()))
            conflict("prepaid orders must be verified before delivery");

        List<OrderItem> lines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(orderId);
        if (lines.isEmpty()) conflict("order has no items");
        Map<Long, String> productTypes = new HashMap<>();
        Map<Long, InventoryBalance> balances = new LinkedHashMap<>();
        Set<Long> deviceIds = new TreeSet<>();
        for (OrderItem line : lines) {
            ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
            Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
            if (product == null) conflict("order item catalog reference is missing");
            productTypes.put(line.getId(), product.getProductType());
            if (!"ACTIVE".equals(line.getReservationStatus())) conflict("order item reservation is not active");
            if (line.getVariantId() == null || balances.containsKey(line.getVariantId())) continue;
            InventoryBalance balance = em.find(InventoryBalance.class, line.getVariantId(), LockModeType.PESSIMISTIC_WRITE);
            if (balance == null) conflict("inventory balance is missing");
            balances.put(line.getVariantId(), balance);
        }
        for (OrderItem line : lines) if (line.getDeviceUnitId() != null) deviceIds.add(line.getDeviceUnitId());
        Map<Long, DeviceUnit> devices = new HashMap<>();
        for (Long deviceId : deviceIds) {
            DeviceUnit device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            if (device == null || !"ALLOCATED".equals(device.getStatus())) conflict("assigned IMEI is unavailable");
            devices.put(deviceId, device);
        }

        LocalDateTime now = LocalDateTime.now();
        for (OrderItem line : lines) {
            InventoryBalance balance = balances.get(line.getVariantId());
            var snapshot = new InventoryReservationTransitionPolicy.Snapshot(line.getId(), line.getVariantId(),
                    productTypes.get(line.getId()), line.getQuantity(), line.getReservationStatus(),
                    line.getAllocationStatus(), line.getDeviceUnitId(), balance.getOnHand(), balance.getReserved());
            InventoryReservationTransitionPolicy.Plan plan;
            try { plan = InventoryReservationTransitionPolicy.plan(snapshot,
                    InventoryReservationTransitionPolicy.Operation.CONSUME); }
            catch (IllegalStateException invalid) { throw new ResponseStatusException(HttpStatus.CONFLICT, invalid.getMessage()); }
            if ("IPHONE".equals(productTypes.get(line.getId()))) {
                DeviceUnit device = devices.get(line.getDeviceUnitId());
                if (device == null || !Objects.equals(device.getVariantId(), line.getVariantId()))
                    conflict("assigned IMEI does not match order line");
                device.setStatus(pickup ? "SOLD" : "IN_TRANSIT"); device.setUpdatedAt(now);
            }
            balance.setOnHand(plan.nextOnHand()); balance.setReserved(plan.nextReserved()); balance.setUpdatedAt(now);
            line.setReservationStatus(plan.nextReservationStatus()); line.setReservationConsumedAt(now);
            if (line.getDeviceUnitId() != null) line.setAllocationStatus("HANDED_OVER");
            line.setHandedOverAt(now);
            InventoryMovement movement = new InventoryMovement();
            movement.setEventKey((pickup ? "FULFILL_PICKUP_" : "FULFILL_DELIVERY_") + line.getId());
            movement.setVariantId(line.getVariantId()); movement.setDeviceUnitId(line.getDeviceUnitId());
            movement.setOrderItemId(line.getId()); movement.setMovementType("HANDOVER");
            movement.setOnHandDelta(plan.onHandDelta()); movement.setReservedDelta(plan.reservedDelta());
            movement.setPerformedBy(actor); movement.setCreatedAt(now); em.persist(movement);
        }
        if (pickup) {
            order.setOrderStatus("COMPLETED"); order.setFulfillmentStatus("DELIVERED");
            order.setCustomerReceivedAt(now); order.setCompletedAt(now);
        } else {
            order.setFulfillmentStatus("IN_TRANSIT"); order.setShippedAt(now);
        }
        order.setUpdatedAt(now); orders.saveAndFlush(order);
        return progress(order);
    }

    private SalesOrder lockOrder(long id) {
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        SalesOrder order = em.find(SalesOrder.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return order;
    }
    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Fulfillment writes are disabled pending SQL concurrency and G4 review");
    }
    private static void invalid(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static void conflict(String message) { throw new ResponseStatusException(HttpStatus.CONFLICT, message); }
    private static Progress progress(SalesOrder order) {
        return new Progress(Long.toString(order.getId()), order.getFulfillmentStatus());
    }
}
