package cyberphone.com.returns.service.impl;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.repository.OrderItemRepository;
import cyberphone.com.returns.entity.ReturnInspection;
import cyberphone.com.returns.entity.ReturnRequest;
import cyberphone.com.returns.repository.ReturnInspectionRepository;
import cyberphone.com.returns.repository.ReturnRequestRepository;
import cyberphone.com.returns.service.ReturnInspectionIdAllocator;
import cyberphone.com.returns.service.ReturnRequestIdAllocator;
import cyberphone.com.returns.service.ReturnService;
import cyberphone.com.warehouse.entity.DeviceUnit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReturnServiceImpl implements ReturnService {
    private static final List<String> ACTIVE = List.of("REQUESTED", "RECEIVED", "INSPECTED",
            "NEEDS_REVIEW", "APPROVED", "REFUND_PENDING", "COMPLETED");
    private static final Set<String> CONDITIONS = Set.of("NEW_SEALED", "OPEN_BOX", "USED", "DAMAGED", "UNKNOWN");

    private final ReturnRequestRepository requests;
    private final ReturnInspectionRepository inspections;
    private final OrderItemRepository items;
    private final ReturnRequestIdAllocator requestIds;
    private final ReturnInspectionIdAllocator inspectionIds;
    private final EntityManager em;
    private final boolean writesEnabled;

    public ReturnServiceImpl(ReturnRequestRepository requests, ReturnInspectionRepository inspections,
            OrderItemRepository items, ReturnRequestIdAllocator requestIds,
            ReturnInspectionIdAllocator inspectionIds, EntityManager em,
            @Value("${cyberphone.sprint5.return-writes-enabled:false}") boolean writesEnabled) {
        this.requests = requests;
        this.inspections = inspections;
        this.items = items;
        this.requestIds = requestIds;
        this.inspectionIds = inspectionIds;
        this.em = em;
        this.writesEnabled = writesEnabled;
    }

    @Override
    @Transactional
    public Summary create(long actor, Create input) {
        requireWritesEnabled();
        if (actor <= 0 || input == null || input.orderId() <= 0 || input.reason() == null
                || input.reason().isBlank() || input.reason().strip().length() > 1000
                || input.reason().chars().anyMatch(Character::isISOControl)) invalid();
        SalesOrder order = em.find(SalesOrder.class, input.orderId(), LockModeType.PESSIMISTIC_WRITE);
        if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"COMPLETED".equals(order.getOrderStatus()) || !"PAID".equals(order.getPaymentStatus())
                || order.getCustomerReceivedAt() == null)
            conflict("only paid, completed and received orders can be returned");
        if (LocalDateTime.now().isAfter(order.getCustomerReceivedAt().plusDays(14)))
            conflict("return window has expired; manager exception requires a separate decision");
        if (requests.findByOrderIdAndStatusIn(order.getId(), ACTIVE).isPresent())
            conflict("an active or completed return already exists for this order");

        LocalDateTime now = LocalDateTime.now();
        long id = requestIds.next();
        ReturnRequest request = ReturnRequest.create(id, "RET-" + id, order.getId(), actor,
                input.reason().strip(), now);
        requests.saveAndFlush(request);
        return summary(request);
    }

    @Override
    @Transactional(readOnly = true)
    public Page list(int page, int size) {
        validatePage(page, size);
        var result = requests.findAllByOrderByRequestedAtDescIdDesc(
                PageRequest.of(page, size, Sort.unsorted()));
        return new Page(result.getContent().stream().map(ReturnServiceImpl::summary).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public Detail detail(long id) {
        if (id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        ReturnRequest request = requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<OrderItem> orderLines = items.findAllByOrderIdOrderByVariantIdAscIdAsc(request.getOrderId());
        Map<Long, ReturnInspection> inspectionByItem = new HashMap<>();
        for (ReturnInspection inspection : inspections.findAllByReturnRequestIdOrderByOrderItemIdAsc(id))
            inspectionByItem.put(inspection.getOrderItemId(), inspection);
        List<Line> output = new ArrayList<>();
        for (OrderItem line : orderLines) {
            ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
            Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
            output.add(new Line(Long.toString(line.getId()), product == null ? line.getProductNameSnapshot() : product.getName(),
                    line.getSkuCodeSnapshot(), product != null && "IPHONE".equals(product.getProductType()),
                    line.getQuantity(), view(inspectionByItem.get(line.getId()), line.getQuantity())));
        }
        return new Detail(summary(request), output);
    }

    @Override
    @Transactional
    public InspectionView inspect(long actor, long returnId, long orderItemId, InspectionInput input) {
        requireWritesEnabled();
        if (actor <= 0 || returnId <= 0 || orderItemId <= 0 || input == null
                || input.receivedQuantity() == null || input.resalableQuantity() == null) invalid();
        ReturnRequest request = em.find(ReturnRequest.class, returnId, LockModeType.PESSIMISTIC_WRITE);
        if (request == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!"REQUESTED".equals(request.getStatus()) && !"RECEIVED".equals(request.getStatus()))
            conflict("return is no longer accepting inspections");
        OrderItem line = em.find(OrderItem.class, orderItemId, LockModeType.PESSIMISTIC_WRITE);
        if (line == null || !Objects.equals(line.getOrderId(), request.getOrderId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (input.note() != null
                && (input.note().length() > 1000 || input.note().chars().anyMatch(Character::isISOControl)))
            invalid();
        if (input.receivedQuantity() < 0 || line.getQuantity() == null
                || input.receivedQuantity() > line.getQuantity() || input.resalableQuantity() < 0
                || input.resalableQuantity() > input.receivedQuantity()) invalid();

        ProductVariant variant = em.find(ProductVariant.class, line.getVariantId());
        Product product = variant == null ? null : em.find(Product.class, variant.getProductId());
        if (product == null) conflict("order item catalog reference is missing");
        Long deviceId = line.getDeviceUnitId();
        String condition = input.condition();
        if ("IPHONE".equals(product.getProductType())) {
            if (line.getQuantity() != 1 || deviceId == null) conflict("phone return must match one sold IMEI");
            if (input.receivedQuantity() > 0 && (condition == null || !CONDITIONS.contains(condition))) invalid();
            if (input.receivedQuantity() == 0 && condition != null) invalid();
            if ("NEW_SEALED".equals(condition)) {
                if (input.resalableQuantity() != input.receivedQuantity()) invalid();
            } else if (input.resalableQuantity() != 0) {
                conflict("only NEW_SEALED phones may return to sellable inventory");
            }
        } else if ("ACCESSORY".equals(product.getProductType())) {
            if (deviceId != null || condition != null) invalid();
        } else {
            conflict("unsupported product type");
        }

        ReturnInspection inspection = inspections.findByReturnRequestIdAndOrderItemId(returnId, orderItemId)
                .orElse(null);
        if (inspection != null && inspection.getReceivedQuantity() != null
                && inspection.getReceivedQuantity() > 0 && input.receivedQuantity() == 0)
            conflict("received goods cannot be withdrawn from the inspection record");
        DeviceUnit device = null;
        if (deviceId != null && input.receivedQuantity() > 0) {
            device = em.find(DeviceUnit.class, deviceId, LockModeType.PESSIMISTIC_WRITE);
            boolean firstReceipt = inspection == null || inspection.getReceivedQuantity() == null
                    || inspection.getReceivedQuantity() == 0;
            if (device == null || (firstReceipt && !"SOLD".equals(device.getStatus()))
                    || (!firstReceipt && !"RETURN_PENDING_CHECK".equals(device.getStatus())))
                conflict("returned IMEI is not in the expected sold or pending-check state");
        }
        LocalDateTime now = LocalDateTime.now();
        String status = input.receivedQuantity().equals(line.getQuantity()) ? "COMPLETED" : "EXCEPTION";
        if (inspection == null) {
            inspection = ReturnInspection.create(inspectionIds.next(), "CUSTOMER_RETURN", returnId,
                    orderItemId, deviceId, input.receivedQuantity(), input.resalableQuantity(), status,
                    condition, actor, actor, now, normalize(input.note()), now);
            em.persist(inspection);
        } else {
            if (inspection.getRestockedAt() != null || inspection.getReturnedToCustomerAt() != null)
                conflict("inspection has already been finalized");
            inspection.setReceivedQuantity(input.receivedQuantity());
            inspection.setResalableQuantity(input.resalableQuantity());
            inspection.setInspectionStatus(status);
            inspection.setConditionAfterInspection(condition);
            inspection.setReceivedBy(actor);
            inspection.setInspectedBy(actor);
            inspection.setInspectedAt(now);
            inspection.setNote(normalize(input.note()));
        }
        if (input.receivedQuantity() > 0) line.setReturnedAt(now);
        if (device != null) {
            device.setStatus("RETURN_PENDING_CHECK");
            device.setUpdatedAt(now);
            line.setAllocationStatus("RETURNED");
        }
        request.setStatus("RECEIVED");
        request.setReceivedAt(request.getReceivedAt() == null ? now : request.getReceivedAt());
        request.setUpdatedAt(now);
        requests.saveAndFlush(request);
        em.flush();
        return view(inspection, line.getQuantity());
    }

    @Override
    @Transactional
    public Summary finishInspection(long actor, long returnId) {
        requireWritesEnabled();
        if (actor <= 0 || returnId <= 0) invalid();
        ReturnRequest request = em.find(ReturnRequest.class, returnId, LockModeType.PESSIMISTIC_WRITE);
        if (request == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if ("INSPECTED".equals(request.getStatus()) || "NEEDS_REVIEW".equals(request.getStatus()))
            return summary(request);
        if (!"RECEIVED".equals(request.getStatus())) conflict("return has not been received");
        List<OrderItem> orderLines = items.findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(request.getOrderId());
        Map<Long, ReturnInspection> rows = new HashMap<>();
        for (ReturnInspection inspection : inspections.findAllByReturnRequestIdOrderByOrderItemIdAsc(returnId))
            rows.put(inspection.getOrderItemId(), inspection);
        if (orderLines.isEmpty() || orderLines.stream().anyMatch(item -> !rows.containsKey(item.getId())))
            conflict("every order item must have an inspection record");
        boolean exception = orderLines.stream()
                .anyMatch(item -> !"COMPLETED".equals(rows.get(item.getId()).getInspectionStatus()));
        request.setStatus(exception ? "NEEDS_REVIEW" : "INSPECTED");
        request.setReceivedAt(request.getReceivedAt() == null ? LocalDateTime.now() : request.getReceivedAt());
        request.setUpdatedAt(LocalDateTime.now());
        requests.saveAndFlush(request);
        return summary(request);
    }

    private static Summary summary(ReturnRequest request) {
        return new Summary(Long.toString(request.getId()), request.getReturnCode(),
                Long.toString(request.getOrderId()), request.getStatus(), request.getReason(),
                request.getRequestedAt(), request.getReceivedAt());
    }

    private static InspectionView view(ReturnInspection inspection, Integer expectedQuantity) {
        if (inspection == null) return null;
        return new InspectionView(Long.toString(inspection.getId()), Long.toString(inspection.getOrderItemId()),
                inspection.getDeviceUnitId() == null ? null : Long.toString(inspection.getDeviceUnitId()),
                expectedQuantity, inspection.getReceivedQuantity(), inspection.getResalableQuantity(),
                inspection.getConditionAfterInspection(), inspection.getInspectionStatus(), inspection.getNote());
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private void requireWritesEnabled() {
        if (!writesEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "return writes are disabled");
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private static void invalid() { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }

    private static void conflict(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
