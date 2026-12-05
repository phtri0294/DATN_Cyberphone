package cyberphone.com.warehouse.service;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.common.service.IdSequence;
import cyberphone.com.common.service.IdSequence.Table;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.warehouse.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** CODE0078 warehouse source candidate. All writes share one DB transaction; flag OFF by default.
 * Lock order: receipt/order -> ordered line -> inventory balance (sorted by variant ID) -> device.
 * Real SQL Server/JPA tests and group G3 review remain mandatory before enablement.
 */
@Service
public class WarehouseTransitionService {
    public record ImeiInput(List<String> imeis) {}
    public record VoidInput(String reason) {}
    public record Assignment(long orderItemId,long deviceUnitId) {}
    public record AssignInput(List<Assignment> items) {}
    public record Result(long id,String status,int affected) {}
    private final EntityManager em;
    private final IdSequence ids;
    private final boolean enabled;
    public WarehouseTransitionService(EntityManager em,IdSequence ids,
            @Value("${cyberphone.sprint3.stock-transitions-enabled:false}") boolean enabled) {
        this.em=em;this.ids=ids;this.enabled=enabled;
    }
    private void guard() {
        InventoryWritePolicy.enabled(enabled);
        if(!em.isJoinedToTransaction())throw new IllegalStateException("transaction required");
    }
    private ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT,reason);
    }
    private StockReceipt receipt(long id,String expected) {
        InventoryWritePolicy.id(id);
        StockReceipt r=em.find(StockReceipt.class,id,LockModeType.PESSIMISTIC_WRITE);
        if(r==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"receipt not found");
        InventoryWritePolicy.editable(r.getStatus(),expected);
        return r;
    }
    private List<StockReceiptItem> receiptItems(long id) {
        return em.createQuery("select i from StockReceiptItem i where i.receiptId=:id order by i.variantId, i.id",StockReceiptItem.class)
                .setParameter("id",id).getResultList();
    }
    private List<StockReceiptDevice> links(long itemId) {
        return em.createQuery("select l from StockReceiptDevice l where l.receiptItemId=:id order by l.id",StockReceiptDevice.class)
                .setParameter("id",itemId).getResultList();
    }
    private String type(long variantId) {
        ProductVariant variant=em.find(ProductVariant.class,variantId);
        if(variant==null||variant.getProductId()==null)throw conflict("variant missing");
        Product product=em.find(Product.class,variant.getProductId());
        if(product==null)throw conflict("product missing");
        return product.getProductType();
    }
    private InventoryBalance balance(long variantId,boolean initializeForReceipt) {
        InventoryBalance b=em.find(InventoryBalance.class,variantId,LockModeType.PESSIMISTIC_WRITE);
        if(b==null && initializeForReceipt) {
            // An unused SKU has no InventoryBalance row in CODE0072 catalog creation.
            // Insert one zero balance under the same transaction. Competing creates
            // collide on InventoryBalance PK (rollback, never a silent double stock).
            b=new InventoryBalance();b.setVariantId(variantId);
            b.setOnHand(0);b.setReserved(0);b.setVersion(0);
            b.setUpdatedAt(LocalDateTime.now());em.persist(b);em.flush();
        }
        if(b==null)throw conflict("inventory balance row missing");
        InventoryWritePolicy.balance(b.getOnHand(),b.getReserved(),0);
        return b;
    }
    private void movement(long variantId,long actor,String event,int onHandDelta,int reservedDelta,
            Long deviceId,Long receiptItemId,Long linkId,Long orderItemId,LocalDateTime now) {
        InventoryMovement m=new InventoryMovement();
        m.setEventKey(event);m.setVariantId(variantId);m.setMovementType(event.split(":")[0]);
        m.setOnHandDelta(onHandDelta);m.setReservedDelta(reservedDelta);
        m.setDeviceUnitId(deviceId);m.setReceiptItemId(receiptItemId);
        m.setStockReceiptDeviceId(linkId);m.setOrderItemId(orderItemId);
        m.setPerformedBy(actor);m.setCreatedAt(now);em.persist(m);
    }
    /** #52 PUT is idempotent for identical IMEI sets, and requires a DRAFT iPhone line. */
    @Transactional
    public Result bindImeis(long actor,long receiptId,long itemId,ImeiInput input) {
        guard();InventoryWritePolicy.id(actor);
        receipt(receiptId,"DRAFT");InventoryWritePolicy.id(itemId);
        StockReceiptItem item=em.find(StockReceiptItem.class,itemId,LockModeType.PESSIMISTIC_WRITE);
        if(item==null||item.getReceiptId()==null||item.getReceiptId()!=receiptId)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"item not in receipt");
        if(!"IPHONE".equals(type(item.getVariantId())))throw conflict("IMEIs only for IPHONE");
        InventoryWritePolicy.quantity(item.getQuantity());
        if(input==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        boolean clear=input.imeis()!=null && input.imeis().isEmpty();
        if(!clear)InventoryWritePolicy.imeis(input.imeis(),item.getQuantity());
        List<StockReceiptDevice> existing=links(itemId);
        if(!existing.isEmpty()) {
            Set<String> old=new HashSet<>();
            for(StockReceiptDevice link:existing) {
                if(!"DRAFT".equals(link.getLinkStatus()))throw conflict("link not draft");
                DeviceUnit unit=em.find(DeviceUnit.class,link.getDeviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
                if(unit==null||!"RECEIVING".equals(unit.getStatus()))throw conflict("linked device not editable");
                old.add(unit.getImei());
            }
            if(old.equals(new HashSet<>(input.imeis())) && existing.size()==input.imeis().size())
                return new Result(receiptId,"DRAFT",existing.size());
            // Replacing draft links is safe: units are staged, not stocked or referenced elsewhere.
            for(StockReceiptDevice link:existing) {
                DeviceUnit unit=em.find(DeviceUnit.class,link.getDeviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
                if(!em.createQuery("select o.id from OrderItem o where o.deviceUnitId=:id",Long.class)
                        .setParameter("id",unit.getId()).setMaxResults(1).getResultList().isEmpty())
                    throw conflict("device referenced by order");
                em.remove(link);
                em.flush();
                em.remove(unit);
            }
            em.flush();
        }
        if(clear) {
            em.flush();return new Result(receiptId,"DRAFT",0);
        }
        LocalDateTime now=LocalDateTime.now();
        for(String imei:input.imeis()) {
            if(!em.createQuery("select d.id from DeviceUnit d where d.imei=:imei",Long.class)
                    .setParameter("imei",imei).setMaxResults(1).getResultList().isEmpty())
                throw conflict("IMEI already exists");
            DeviceUnit device=new DeviceUnit();device.setId(ids.next(Table.DEVICE_UNIT));
            device.setImei(imei);device.setVariantId(item.getVariantId());device.setStatus("RECEIVING");
            device.setConditionStatus("NEW");device.setCreatedAt(now);device.setUpdatedAt(now);
            em.persist(device);
            StockReceiptDevice link=new StockReceiptDevice();link.setId(ids.next(Table.STOCK_RECEIPT_DEVICE));
            link.setReceiptItemId(itemId);link.setDeviceUnitId(device.getId());
            link.setLinkStatus("DRAFT");link.setLinkedBy(actor);link.setLinkedAt(now);em.persist(link);
        }
        em.flush();return new Result(receiptId,"DRAFT",input.imeis().size());
    }
    /** #50 one transaction: validate all lines before any stock increments. */
    @Transactional
    public Result confirm(long actor,long receiptId) {
        guard();InventoryWritePolicy.id(actor);
        StockReceipt receipt=receipt(receiptId,"DRAFT");
        List<StockReceiptItem> lines=receiptItems(receiptId);
        if(lines.isEmpty()||lines.size()>50)throw conflict("receipt has no valid items");
        LocalDateTime now=LocalDateTime.now();
        for(StockReceiptItem line:lines) {
            InventoryWritePolicy.quantity(line.getQuantity());
            String type=type(line.getVariantId());
            List<StockReceiptDevice> attached=links(line.getId());
            if("IPHONE".equals(type)) {
                if(attached.size()!=line.getQuantity())throw conflict("missing IMEIs for iPhone line");
                for(StockReceiptDevice link:attached) {
                    if(!"DRAFT".equals(link.getLinkStatus()))throw conflict("invalid receipt link state");
                    DeviceUnit unit=em.find(DeviceUnit.class,link.getDeviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
                    if(unit==null||!Objects.equals(unit.getVariantId(),line.getVariantId())
                            ||!"RECEIVING".equals(unit.getStatus()))throw conflict("invalid receipt device");
                    if(!em.createQuery("select o.id from OrderItem o where o.deviceUnitId=:id",Long.class)
                            .setParameter("id",unit.getId()).setMaxResults(1).getResultList().isEmpty())
                        throw conflict("receipt device already ordered");
                }
            } else if("ACCESSORY".equals(type)) {
                if(!attached.isEmpty())throw conflict("accessory cannot have IMEIs");
            } else throw conflict("unsupported product type");
        }
        int count=0;
        for(StockReceiptItem line:lines) {
            InventoryBalance b=balance(line.getVariantId(),true);
            InventoryWritePolicy.balance(b.getOnHand(),b.getReserved(),line.getQuantity());
            b.setOnHand(Math.addExact(b.getOnHand(),line.getQuantity()));b.setUpdatedAt(now);
            movement(line.getVariantId(),actor,"RECEIPT_CONFIRM:"+line.getId(),line.getQuantity(),0,
                    null,line.getId(),null,null,now);
            for(StockReceiptDevice link:links(line.getId())) {
                DeviceUnit unit=em.find(DeviceUnit.class,link.getDeviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
                unit.setStatus("IN_STOCK");unit.setUpdatedAt(now);
                link.setLinkStatus("CONFIRMED");link.setConfirmedAt(now);
            }
            count+=line.getQuantity();
        }
        receipt.setStatus("CONFIRMED");receipt.setConfirmedBy(actor);
        receipt.setConfirmedAt(now);receipt.setUpdatedAt(now);
        em.flush();return new Result(receiptId,"CONFIRMED",count);
    }
    /** #53 only reverses confirmed receipts when ALL units remain on shelf and stock unreserved. */
    @Transactional
    public Result voidConfirmed(long actor,long receiptId,VoidInput input) {
        guard();InventoryWritePolicy.id(actor);
        String reason=InventoryWritePolicy.reason(input==null?null:input.reason());
        StockReceipt receipt=receipt(receiptId,"CONFIRMED");
        List<StockReceiptItem> lines=receiptItems(receiptId);
        if(lines.isEmpty())throw conflict("receipt lines missing");
        LocalDateTime now=LocalDateTime.now();int count=0;
        for(StockReceiptItem line:lines) {
            InventoryWritePolicy.quantity(line.getQuantity());
            InventoryBalance b=balance(line.getVariantId(),false);
            InventoryWritePolicy.balance(b.getOnHand(),b.getReserved(),-line.getQuantity());
            List<StockReceiptDevice> attached=links(line.getId());
            if("IPHONE".equals(type(line.getVariantId())) && attached.size()!=line.getQuantity())
                throw conflict("receipt IMEI count changed");
            for(StockReceiptDevice link:attached) {
                if(!"CONFIRMED".equals(link.getLinkStatus()))throw conflict("link is not confirmed");
                DeviceUnit unit=em.find(DeviceUnit.class,link.getDeviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
                if(unit==null||!"IN_STOCK".equals(unit.getStatus()))throw conflict("device no longer in shelf stock");
                if(!em.createQuery("select o.id from OrderItem o where o.deviceUnitId=:id",Long.class)
                        .setParameter("id",unit.getId()).setMaxResults(1).getResultList().isEmpty())
                    throw conflict("device assigned to order");
                unit.setStatus("VOIDED");unit.setUpdatedAt(now);
                link.setLinkStatus("VOIDED");link.setVoidedAt(now);
            }
            b.setOnHand(b.getOnHand()-line.getQuantity());b.setUpdatedAt(now);
            movement(line.getVariantId(),actor,"RECEIPT_VOID:"+line.getId(),-line.getQuantity(),0,
                    null,line.getId(),null,null,now);
            count+=line.getQuantity();
        }
        receipt.setStatus("VOIDED");receipt.setVoidApprovedBy(actor);
        receipt.setVoidReason(reason);receipt.setVoidedAt(now);receipt.setUpdatedAt(now);
        em.flush();return new Result(receiptId,"VOIDED",count);
    }
    /** #45: assign only confirmed, reserved one-unit iPhone lines, never decrease stock here. */
    @Transactional
    public Result assignImeis(long actor,long orderId,AssignInput input) {
        guard();InventoryWritePolicy.id(actor);InventoryWritePolicy.id(orderId);
        SalesOrder order=em.find(SalesOrder.class,orderId,LockModeType.PESSIMISTIC_WRITE);
        if(order==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"order not found");
        if(!"CONFIRMED".equals(order.getOrderStatus()))throw conflict("order not confirmed");
        if(input==null||input.items()==null||input.items().isEmpty()||input.items().size()>50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"invalid assignment list");
        List<Assignment> requests=new ArrayList<>(input.items());
        requests.sort(Comparator.comparingLong(Assignment::orderItemId));
        Set<Long> lineIds=new HashSet<>(),deviceIds=new HashSet<>();
        for(Assignment a:requests) {
            if(a==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            InventoryWritePolicy.id(a.orderItemId());InventoryWritePolicy.id(a.deviceUnitId());
            if(!lineIds.add(a.orderItemId())||!deviceIds.add(a.deviceUnitId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"duplicate line or device");
        }
        List<OrderItem> orderItems=new ArrayList<>();
        for(Assignment a:requests) {
            OrderItem line=em.find(OrderItem.class,a.orderItemId(),LockModeType.PESSIMISTIC_WRITE);
            if(line==null||line.getOrderId()==null||line.getOrderId()!=orderId)
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,"order line not found");
            if(!"IPHONE".equals(type(line.getVariantId()))||line.getQuantity()==null||line.getQuantity()!=1
                    ||!"ACTIVE".equals(line.getReservationStatus()))throw conflict("line not assignable");
            if(line.getDeviceUnitId()!=null && line.getDeviceUnitId()!=a.deviceUnitId())throw conflict("line already assigned");
            orderItems.add(line);
        }
        // Same lock order as checkout's stock operation for potential concurrency.
        Set<Long> variants=new TreeSet<>();
        for(OrderItem i:orderItems)variants.add(i.getVariantId());
        for(Long variant:variants)balance(variant,false);
        LocalDateTime now=LocalDateTime.now();int newAssignments=0;
        for(int i=0;i<requests.size();i++) {
            Assignment a=requests.get(i);OrderItem line=orderItems.get(i);
            DeviceUnit unit=em.find(DeviceUnit.class,a.deviceUnitId(),LockModeType.PESSIMISTIC_WRITE);
            if(unit==null||!Objects.equals(unit.getVariantId(),line.getVariantId()))throw conflict("IMEI wrong SKU");
            if(Objects.equals(line.getDeviceUnitId(),unit.getId()) &&
                    "ASSIGNED".equals(line.getAllocationStatus()) && "RESERVED".equals(unit.getStatus()))continue;
            if(line.getDeviceUnitId()!=null||!"NOT_ASSIGNED".equals(line.getAllocationStatus())
                    ||!"IN_STOCK".equals(unit.getStatus()))throw conflict("IMEI unavailable");
            if(!em.createQuery("select o.id from OrderItem o where o.deviceUnitId=:id",Long.class)
                    .setParameter("id",unit.getId()).setMaxResults(1).getResultList().isEmpty())
                throw conflict("IMEI already allocated");
            unit.setStatus("RESERVED");unit.setUpdatedAt(now);
            line.setDeviceUnitId(unit.getId());line.setDeviceConditionSnapshot(unit.getConditionStatus());
            line.setAllocationStatus("ASSIGNED");line.setAssignedAt(now);
            movement(line.getVariantId(),actor,"ASSIGN_IMEI:"+line.getId(),0,0,
                    unit.getId(),null,null,line.getId(),now);
            newAssignments++;
        }
        em.flush();return new Result(orderId,"ASSIGNED",newAssignments);
    }
}
