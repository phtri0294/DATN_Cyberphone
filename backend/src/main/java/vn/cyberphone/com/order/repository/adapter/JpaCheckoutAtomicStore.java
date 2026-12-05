package cyberphone.com.order.repository.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import cyberphone.com.cart.repository.CartItemRepository;
import cyberphone.com.account.repository.CustomerRepository;
import cyberphone.com.account.entity.Customer;
import cyberphone.com.order.service.CheckoutFingerprintPolicy;
import cyberphone.com.order.service.CheckoutIdempotencyPolicy;
import cyberphone.com.discount.entity.Discount;
import cyberphone.com.order.dto.CheckoutQuote;
import cyberphone.com.order.dto.CheckoutQuoteLine;
import cyberphone.com.order.dto.CheckoutReplayData;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.order.entity.SalesOrder;
import cyberphone.com.order.service.CheckoutAtomicStore;
import cyberphone.com.order.service.CheckoutSubmissionGuard;
import cyberphone.com.warehouse.entity.InventoryBalance;
import cyberphone.com.warehouse.entity.InventoryMovement;

/** CODE0036 persistent CANDIDATE (requires Hibernate/SQL Server testing and G4 review).
 * Input observations are valid ONLY while the CheckoutAtomicSubmitService's OUTER
 * transaction holds the AppUser, stock, price and coupon locks. SQL UNIQUE request_key
 * and movement event_key protect against races; unique failures MUST rollback.
 */
public class JpaCheckoutAtomicStore implements CheckoutAtomicStore {
    private final EntityManager em;
    private final CartItemRepository carts;
    private final CustomerRepository customers;
    public JpaCheckoutAtomicStore(EntityManager em, CartItemRepository carts, CustomerRepository customers) {
        this.em=Objects.requireNonNull(em); this.carts=Objects.requireNonNull(carts);
        this.customers=Objects.requireNonNull(customers);
    }
    @Override public void requireJoinedTransaction() {
        if (!em.isJoinedToTransaction())
            throw new IllegalStateException("Checkout write requires active joined DB transaction");
    }
    @Override public CheckoutReplayData commitLocked(CheckoutSubmissionGuard.Observation guard,
            CheckoutWireRequest request, CheckoutQuote quote, LocalDateTime now) {
        requireJoinedTransaction();
        Objects.requireNonNull(guard);Objects.requireNonNull(request);
        Objects.requireNonNull(quote);Objects.requireNonNull(now);
        if (guard.stage()!=CheckoutSubmissionGuard.Stage.NEEDS_AUTHORITATIVE_PRICE_AND_COMMIT)
            throw new IllegalStateException("cannot write replay/unchecked Checkout");
        long owner=guard.ownerUserId();
        if (!CheckoutIdempotencyPolicy.scopedKey(owner,request.idempotencyKey()).equals(guard.scopedKey())
                || !CheckoutFingerprintPolicy.sha256(request.intent()).equals(guard.requestHash()))
            throw new IllegalStateException("trusted checkout identity changed");
        Customer customer=customers.findByUserId(owner).orElseThrow(
                ()->new IllegalStateException("online CUSTOMER profile missing"));
        if (customer.getId()==null || customer.getId()<=0
                || customer.getUserId()==null || customer.getUserId()!=owner)
            throw new IllegalStateException("online customer ownership mismatch");
        List<CheckoutQuoteLine> lines=quote.lines();
        if (owner<=0 || lines.isEmpty() || lines.size()!=guard.cart().size()
                || lines.size()!=guard.inventory().size()
                || lines.size()!=request.intent().cartLines().size())
            throw new IllegalStateException("unchecked Cart/Stock/Quote correspondence");
        for (int i=0;i<lines.size();i++) {
            CheckoutQuoteLine line=lines.get(i);
            if (line.variantId()!=guard.cart().get(i).variantId()
                    || line.variantId()!=guard.inventory().get(i).variantId()
                    || line.quantity()!=guard.cart().get(i).quantity()
                    || line.quantity()!=request.intent().cartLines().get(i).quantity()
                    || line.quantity()<1 || line.quantity()>20)
                throw new IllegalStateException("authoritative quote mismatch");
        }
        // Source was locked PESSIMISTIC_WRITE by quote adapter. JPA identity map must retain it.
        if ((quote.discountId()==null)!=(request.intent().couponCode()==null))
            throw new IllegalStateException("unverified coupon in quote");
        if (quote.discountId()!=null && !request.intent().couponCode().equals(quote.discountCode()))
            throw new IllegalStateException("coupon code mismatch");

        SalesOrder order=new SalesOrder();
        order.setOrderCode("CP-"+UUID.randomUUID().toString().replace("-","").toUpperCase(java.util.Locale.ROOT));
        order.setRequestKey(guard.scopedKey());
        order.setRequestHash(guard.requestHash());
        order.setChannel("ONLINE");
        order.setCustomerId(customer.getId());
        order.setCreatedByUserId(owner);
        order.setRecipientName(request.intent().recipientName());
        order.setRecipientPhone(request.intent().recipientPhone());
        order.setDeliveryAddress(request.intent().deliveryAddress());
        order.setOrderStatus("PENDING");
        order.setPaymentStatus("UNPAID");
        order.setFulfillmentStatus("NOT_STARTED");
        order.setFulfillmentMethod(request.intent().fulfillmentMethod());
        order.setPaymentMethod("QR".equals(request.intent().paymentMethod())
                ?"BANK_TRANSFER":"COD"); // DD_V36 stores BANK_TRANSFER, client method QR.
        if ("QR".equals(request.intent().paymentMethod())) {
            order.setPaymentDueAt(now.plusMinutes(30));
            order.setPaymentReviewStatus("NOT_REPORTED");
        }
        order.setCouponStatus(quote.discountId()==null?"NONE":"HELD");
        order.setSubtotal(quote.subtotal());
        order.setSkuDiscountTotal(quote.skuDiscountTotal());
        order.setMerchandiseAmount(quote.merchandiseAmount());
        order.setDiscountId(quote.discountId());
        order.setDiscountCodeSnapshot(quote.discountCode());
        order.setOrderDiscountTotal(quote.orderDiscountTotal());
        order.setShippingFee(quote.shippingFee());
        order.setGrandTotal(quote.grandTotal());
        order.setCreatedAt(now);order.setUpdatedAt(now);
        em.persist(order);
        em.flush(); // Sequence-generated SalesOrder ID, still NOT a DB commit.
        if (order.getId()==null || order.getId()<=0) throw new IllegalStateException("missing order id");

        for (CheckoutQuoteLine line:lines) {
            // IPHONE units are individually represented in OrderItem without pre-allocating an IMEI.
            int parts="IPHONE".equals(line.productType())?line.quantity():1;
            if (!"IPHONE".equals(line.productType()) && !"ACCESSORY".equals(line.productType()))
                throw new IllegalStateException("unknown product type");
            for (int part=0;part<parts;part++) {
                int qty="IPHONE".equals(line.productType())?1:line.quantity();
                OrderItem item=new OrderItem();
                item.setOrderId(order.getId());item.setVariantId(line.variantId());
                item.setProductNameSnapshot(line.productName());item.setSkuCodeSnapshot(line.skuCode());
                item.setVariantSnapshot(line.variantName());
                item.setQuantity(qty);item.setUnitListPrice(line.unitListPrice());
                item.setUnitSellingPrice(line.unitSellingPrice());
                item.setSkuDiscountTotal("IPHONE".equals(line.productType())
                        ?line.unitListPrice().subtract(line.unitSellingPrice()):line.skuDiscountTotal());
                item.setLineTotal("IPHONE".equals(line.productType())
                        ?line.unitSellingPrice():line.lineTotal());
                item.setReservationStatus("ACTIVE");item.setAllocationStatus("NOT_ASSIGNED");
                item.setReservedAt(now);
                em.persist(item);em.flush();
                if (item.getId()==null || item.getId()<=0) throw new IllegalStateException("missing order item id");
                InventoryMovement movement=new InventoryMovement();
                movement.setEventKey("CHECKOUT_RESERVE_"+item.getId());
                movement.setVariantId(line.variantId());movement.setOrderItemId(item.getId());
                movement.setMovementType("RESERVE");movement.setOnHandDelta(0);
                movement.setReservedDelta(qty);movement.setPerformedBy(owner);
                movement.setNote("checkout reservation; QR/COD unpaid");movement.setCreatedAt(now);
                em.persist(movement);
            }
        }
        for (int i=0;i<lines.size();i++) {
            CheckoutQuoteLine line=lines.get(i);
            InventoryBalance stock=em.find(InventoryBalance.class,line.variantId(),LockModeType.PESSIMISTIC_WRITE);
            if (stock==null || stock.getOnHand()==null || stock.getReserved()==null
                    || stock.getVersion()==null || stock.getOnHand()<0 || stock.getReserved()<0
                    || stock.getReserved()>stock.getOnHand()
                    || stock.getOnHand()-stock.getReserved()<line.quantity())
                throw new IllegalStateException("stock changed during Checkout");
            stock.setReserved(Math.addExact(stock.getReserved(),line.quantity()));
            stock.setUpdatedAt(now); // @Version handles version change.
        }
        if (quote.discountId()!=null) {
            Discount coupon=em.find(Discount.class,quote.discountId(),LockModeType.PESSIMISTIC_WRITE);
            if (coupon==null || coupon.getUsageCount()==null || coupon.getVersion()==null
                    || !"ACTIVE".equals(coupon.getStatus())
                    || !Objects.equals(coupon.getCode(),quote.discountCode())
                    || coupon.getUsageCount()<0 || (coupon.getUsageLimit()!=null
                    && coupon.getUsageCount()>=coupon.getUsageLimit()))
                throw new IllegalStateException("coupon exhausted or changed during Checkout");
            coupon.setUsageCount(Math.addExact(coupon.getUsageCount(),1));
            coupon.setUpdatedAt(now);
        }
        // All deletes use BOTH verified owner and variant; there is no unscoped cart wipe.
        for (CheckoutQuoteLine line:lines) {
            long n=carts.deleteByUserIdAndVariantId(owner,line.variantId());
            if (n!=1) throw new IllegalStateException("cart changed during Checkout delete");
        }
        em.flush(); // Propagate DB unique/FK/version failures before returning; transaction still uncommitted.
        return new CheckoutReplayData(order.getId(),order.getOrderCode(),order.getOrderStatus(),
                order.getPaymentStatus(),order.getFulfillmentStatus());
    }
}
