package cyberphone.com.order.service;

import cyberphone.com.catalog.entity.Product;
import cyberphone.com.catalog.entity.ProductVariant;
import cyberphone.com.common.service.IdSequence;
import cyberphone.com.common.service.IdSequence.Table;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.payment.entity.PaymentTransaction;
import cyberphone.com.warehouse.entity.DeviceUnit;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.warehouse.entity.InventoryMovement;
import cyberphone.com.warehouse.service.InventoryWritePolicy;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** CODE0078 #37 cash-only POS. The cashier must explicitly acknowledge real cash received.
 * SQL UNIQUE request_key + one transaction protect replay; no network/payment gateway assumption.
 * Until G3/G4 + SQL tests, pos-writes-enabled remains false.
 */
@Service
public class PosOrderService {
    public record PosLine(Long variantId,Integer quantity,List<Long> deviceUnitIds) {}
    public record PosInput(String requestKey,String customerName,List<PosLine> lines,
            BigDecimal cashReceived,Boolean cashAccepted) {}
    public record PosResult(long id,String orderCode,String status,BigDecimal total,BigDecimal change,boolean replayed) {}
    private record Price(PosLine line, ProductVariant variant, Product product,BigDecimal price,BigDecimal listPrice) {}
    private final EntityManager em;
    private final IdSequence ids;
    private final boolean enabled;
    public PosOrderService(EntityManager em,IdSequence ids,
            @Value("${cyberphone.sprint3.pos-writes-enabled:false}") boolean enabled) {
        this.em=em;this.ids=ids;this.enabled=enabled;
    }
    private static ResponseStatusException invalid(String s) {return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
    private static ResponseStatusException conflict(String s) {return new ResponseStatusException(HttpStatus.CONFLICT,s);}
    private static String digest(String value) {
        try {
            byte[] data=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(data);
        } catch(NoSuchAlgorithmException e) {throw new IllegalStateException(e);}
    }
    private static String fingerprint(PosInput in,List<PosLine> ordered) {
        String name=Objects.toString(in.customerName(),"").strip();
        StringBuilder sb=new StringBuilder("POS-V1:").append(name.length()).append(":").append(name);
        for(PosLine line:ordered) {
            sb.append('|').append(line.variantId()).append(':').append(line.quantity()).append(':');
            if(line.deviceUnitIds()!=null)
                line.deviceUnitIds().stream().sorted().forEach(d->sb.append(d).append(','));
        }
        return digest(sb.append('|').append(in.cashReceived().toPlainString()).append('|').append(in.cashAccepted()).toString());
    }
    @Transactional
    public PosResult create(long actor,PosInput input) {
        InventoryWritePolicy.enabled(enabled);
        if(!em.isJoinedToTransaction())throw new IllegalStateException("POS requires one transaction");
        InventoryWritePolicy.id(actor);
        if(input==null||input.requestKey()==null||!input.requestKey().matches("[A-Z0-9]{16,64}")
                ||input.lines()==null||input.lines().isEmpty()||input.lines().size()>30
                ||!Boolean.TRUE.equals(input.cashAccepted()) ||input.cashReceived()==null
                ||input.cashReceived().scale()>2 ||input.cashReceived().signum()<0
                ||input.cashReceived().compareTo(new BigDecimal("99999999999999999.99"))>0)
            throw invalid("invalid POS request or missing cashier cash confirmation");
        String name=input.customerName()==null?null:input.customerName().strip();
        if(name!=null&&(name.length()>150||name.chars().anyMatch(Character::isISOControl)))throw invalid("invalid customer name");
        String key="POS_"+actor+"_"+input.requestKey();
        if(key.length()>120)throw invalid("request key too long");
        List<PosLine> ordered=new ArrayList<>(input.lines());
        ordered.sort(Comparator.comparing(PosLine::variantId,Comparator.nullsFirst(Comparator.naturalOrder())));
        Set<Long> seen=new HashSet<>();Set<Long> devices=new HashSet<>();
        for(PosLine line:ordered) {
            if(line==null||line.variantId()==null||line.variantId()<1)throw invalid("invalid SKU");
            InventoryWritePolicy.quantity(line.quantity());
            if(line.quantity()>20||!seen.add(line.variantId()))throw invalid("duplicate SKU or quantity exceeds 20");
            if(line.deviceUnitIds()!=null)for(Long device:line.deviceUnitIds())
                if(device==null||device<1||!devices.add(device))throw invalid("duplicate/invalid IMEI device ID");
        }
        String requestHash=fingerprint(input,ordered);
        List<SalesOrder> previous=em.createQuery("select o from SalesOrder o where o.requestKey=:key",SalesOrder.class)
                .setParameter("key",key).setMaxResults(1).getResultList();
        if(!previous.isEmpty()) {
            SalesOrder o=previous.get(0);
            if(!"POS".equals(o.getChannel())||!requestHash.equals(o.getRequestHash()))throw conflict("POS requestKey reused with different payload");
            return new PosResult(o.getId(),o.getOrderCode(),o.getOrderStatus(),o.getGrandTotal(),
                    input.cashReceived().subtract(o.getGrandTotal()),true);
        }
        LocalDateTime now=LocalDateTime.now();List<Price> prices=new ArrayList<>();
        BigDecimal subtotal=BigDecimal.ZERO,total=BigDecimal.ZERO;
        // Stable SKU lock order; lock authoritative catalog/price then stock before devices.
        for(PosLine line:ordered) {
            ProductVariant variant=em.find(ProductVariant.class,line.variantId(),LockModeType.PESSIMISTIC_WRITE);
            if(variant==null||!"ACTIVE".equals(variant.getStatus()))throw conflict("SKU unavailable");
            Product product=em.find(Product.class,variant.getProductId());
            if(product==null||!"ACTIVE".equals(product.getStatus()))throw conflict("product unavailable");
            BigDecimal list=variant.getPrice();BigDecimal sale=variant.getSalePrice();
            if(list==null||list.signum()<0 || (sale!=null&&(sale.signum()<0||sale.compareTo(list)>0)))
                throw conflict("invalid catalog price");
            BigDecimal unit=(sale!=null && variant.getSaleStartAt()!=null && variant.getSaleEndAt()!=null
                    && !now.isBefore(variant.getSaleStartAt()) && now.isBefore(variant.getSaleEndAt()))?sale:list;
            if(unit.scale()>2 || list.scale()>2)throw conflict("invalid money precision");
            if("IPHONE".equals(product.getProductType())) {
                if(line.deviceUnitIds()==null||line.deviceUnitIds().size()!=line.quantity())
                    throw invalid("one IMEI device required per iPhone");
            } else if("ACCESSORY".equals(product.getProductType())) {
                if(line.deviceUnitIds()!=null&&!line.deviceUnitIds().isEmpty())throw invalid("accessories have no IMEI");
            } else throw conflict("unsupported POS product type");
            subtotal=subtotal.add(list.multiply(BigDecimal.valueOf(line.quantity())));
            total=total.add(unit.multiply(BigDecimal.valueOf(line.quantity())));
            prices.add(new Price(line,variant,product,unit,list));
        }
        if(total.compareTo(new BigDecimal("99999999999999999.99"))>0||input.cashReceived().compareTo(total)<0)
            throw invalid("cash received is less than order total");
        Map<Long,InventoryBalance> balances=new HashMap<>();
        for(Price p:prices) {
            InventoryBalance b=em.find(InventoryBalance.class,p.line().variantId(),LockModeType.PESSIMISTIC_WRITE);
            if(b==null)throw conflict("stock row missing");
            InventoryWritePolicy.balance(b.getOnHand(),b.getReserved(),-p.line().quantity());
            balances.put(p.line().variantId(),b);
        }
        Map<Long,DeviceUnit> units=new HashMap<>();
        for(Long deviceId:new TreeSet<>(devices)) {
            DeviceUnit unit=em.find(DeviceUnit.class,deviceId,LockModeType.PESSIMISTIC_WRITE);
            if(unit==null||!"IN_STOCK".equals(unit.getStatus()))throw conflict("IMEI not available");
            if(!em.createQuery("select i.id from OrderItem i where i.deviceUnitId=:deviceId",Long.class)
                    .setParameter("deviceId",deviceId).setMaxResults(1).getResultList().isEmpty())
                throw conflict("IMEI allocated to another order");
            units.put(deviceId,unit);
        }
        for(Price p:prices)if(p.line().deviceUnitIds()!=null)for(Long deviceId:p.line().deviceUnitIds())
            if(!Objects.equals(units.get(deviceId).getVariantId(),p.line().variantId()))throw conflict("IMEI wrong SKU");
        SalesOrder order=new SalesOrder();
        order.setOrderCode("POS-"+UUID.randomUUID().toString().replace("-","").toUpperCase(Locale.ROOT));
        order.setRequestKey(key);order.setRequestHash(requestHash);order.setChannel("POS");
        order.setCreatedByUserId(actor);order.setRecipientName(name);
        order.setOrderStatus("COMPLETED");order.setPaymentStatus("PAID");
        order.setFulfillmentStatus("COMPLETED");order.setFulfillmentMethod("PICKUP");
        order.setPaymentMethod("CASH");order.setPaymentReviewStatus("CASHIER_CONFIRMED");
        order.setVerificationExtensionUsed(false);order.setConfirmedAt(now);order.setCompletedAt(now);
        order.setSubtotal(subtotal);order.setSkuDiscountTotal(subtotal.subtract(total));
        order.setMerchandiseAmount(total);order.setOrderDiscountTotal(BigDecimal.ZERO);
        order.setShippingFee(BigDecimal.ZERO);order.setGrandTotal(total);order.setCreatedAt(now);order.setUpdatedAt(now);
        em.persist(order);em.flush();
        for(Price p:prices) {
            int count="IPHONE".equals(p.product().getProductType())?p.line().quantity():1;
            for(int index=0;index<count;index++) {
                int qty=count==1?p.line().quantity():1;
                Long deviceId="IPHONE".equals(p.product().getProductType())?p.line().deviceUnitIds().get(index):null;
                OrderItem item=new OrderItem();item.setOrderId(order.getId());
                item.setVariantId(p.line().variantId());item.setDeviceUnitId(deviceId);
                item.setProductNameSnapshot(p.product().getName());item.setSkuCodeSnapshot(p.variant().getSkuCode());
                item.setVariantSnapshot(p.variant().getVariantName());item.setQuantity(qty);
                item.setUnitListPrice(p.listPrice());item.setUnitSellingPrice(p.price());
                item.setSkuDiscountTotal(p.listPrice().subtract(p.price()).multiply(BigDecimal.valueOf(qty)));
                item.setLineTotal(p.price().multiply(BigDecimal.valueOf(qty)));
                item.setReservationStatus("NOT_RESERVED");
                item.setAllocationStatus(deviceId==null?"NOT_ASSIGNED":"ASSIGNED");
                item.setHandedOverAt(now);
                if(deviceId!=null) {
                    DeviceUnit device=units.get(deviceId);device.setStatus("SOLD");device.setUpdatedAt(now);
                    item.setDeviceConditionSnapshot(device.getConditionStatus());item.setAssignedAt(now);
                }
                em.persist(item);em.flush();
                InventoryMovement m=new InventoryMovement();m.setEventKey("POS_SALE:"+item.getId());
                m.setVariantId(item.getVariantId());m.setDeviceUnitId(deviceId);m.setOrderItemId(item.getId());
                m.setMovementType("POS_SALE");m.setOnHandDelta(-qty);m.setReservedDelta(0);
                m.setPerformedBy(actor);m.setCreatedAt(now);em.persist(m);
            }
            InventoryBalance b=balances.get(p.line().variantId());
            b.setOnHand(b.getOnHand()-p.line().quantity());b.setUpdatedAt(now);
        }
        PaymentTransaction cash=new PaymentTransaction();cash.setId(ids.next(Table.PAYMENT_TRANSACTION));
        cash.setTransactionCode("CASH-"+order.getId());cash.setOrderId(order.getId());cash.setPaymentMethod("CASH");
        cash.setPaymentSource("POS_CASHIER");cash.setAmount(total);cash.setAppliedAmount(total);
        cash.setStatus("SUCCESS");cash.setReconciliationStatus("MANUAL_CONFIRMED");
        cash.setReconciliationReason("Cash confirmed by cashier; no external banking verification");
        cash.setConfirmedBy(actor);cash.setConfirmedAt(now);cash.setCreatedAt(now);cash.setUpdatedAt(now);
        em.persist(cash);em.flush();
        return new PosResult(order.getId(),order.getOrderCode(),order.getOrderStatus(),total,
                input.cashReceived().subtract(total),false);
    }
}
