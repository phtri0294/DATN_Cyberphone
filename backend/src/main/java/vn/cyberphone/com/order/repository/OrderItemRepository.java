package cyberphone.com.order.repository;

import cyberphone.com.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    java.util.List<OrderItem> findAllByOrderIdOrderByVariantIdAscIdAsc(Long orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    java.util.List<OrderItem> findAllForUpdateByOrderIdOrderByVariantIdAscIdAsc(Long orderId);
    boolean existsByDeviceUnitIdAndAllocationStatusIn(Long deviceUnitId,
            java.util.Collection<String> allocationStatuses);

    @org.springframework.data.jpa.repository.Query("""
            select i from OrderItem i join i.orderIdRef o
            where i.id = :itemId and o.createdByUserId = :ownerId and o.channel = 'ONLINE'
              and o.orderStatus = 'COMPLETED' and o.paymentStatus = 'PAID'
              and o.customerReceivedAt is not null
            """)
    java.util.Optional<OrderItem> findReviewEligibleItem(long itemId, long ownerId);
    java.util.Optional<OrderItem> findByIdAndOrderId(Long id, Long orderId);
}
