package cyberphone.com.order.repository;

import cyberphone.com.order.entity.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<SalesOrder> findTopById(Long id);
    Page<SalesOrder> findByCreatedByUserIdAndChannel(Long userId, String channel, Pageable pageable);
    java.util.Optional<SalesOrder> findByIdAndCreatedByUserIdAndChannel(Long id, Long userId, String channel);

    Page<SalesOrder> findByChannelAndPaymentMethodAndPaymentReviewStatusAndPaymentStatusOrderByPaymentReportedAtAscIdAsc(
            String channel, String paymentMethod, String paymentReviewStatus,
            String paymentStatus, Pageable pageable);
    Page<SalesOrder> findByFulfillmentStatusInOrderByCreatedAtAscIdAsc(
            java.util.Collection<String> statuses, Pageable pageable);

    @Query("select o.id from SalesOrder o where o.channel = 'ONLINE' "
            + "and o.paymentMethod = 'BANK_TRANSFER' and o.paymentStatus = 'UNPAID' "
            + "and o.orderStatus = 'PENDING' and o.fulfillmentStatus = 'NOT_STARTED' "
            + "and ((o.paymentReviewStatus = 'NOT_REPORTED' and o.paymentReportedAt is null "
            + "and ((o.paymentDueAt is not null and o.paymentDueAt <= :now) "
            + "or (o.paymentDueAt is null and o.createdAt <= :initialCutoff))) "
            + "or (o.paymentReviewStatus = 'CUSTOMER_REPORTED' and o.paymentReportedAt is not null "
            + "and o.verificationDueAt is not null and o.verificationDueAt <= :now)) "
            + "and o.id > :afterId order by o.id asc")
    List<Long> findExpiredUnpaidBankTransferOrderIds(@Param("now") LocalDateTime now,
            @Param("initialCutoff") LocalDateTime initialCutoff,
            @Param("afterId") Long afterId, Pageable pageable);

    @Query("select o.id from SalesOrder o where o.channel = 'ONLINE' "
            + "and o.fulfillmentMethod = 'PICKUP' and o.fulfillmentStatus = 'READY_FOR_PICKUP' "
            + "and o.orderStatus = 'CONFIRMED' and o.paymentStatus = 'PAID' "
            + "and o.pickupEscalatedAt is null "
            + "and ((o.pickupDueAt is not null and o.pickupDueAt <= :now) "
            + "or (o.pickupDueAt is null and o.readyForPickupAt is not null "
            + "and o.readyForPickupAt <= :legacyCutoff)) "
            + "and o.id > :afterId order by o.id asc")
    List<Long> findPickupEscalationOrderIds(@Param("now") LocalDateTime now,
            @Param("legacyCutoff") LocalDateTime legacyCutoff,
            @Param("afterId") Long afterId, Pageable pageable);

    /** Derived JPA query, owner-scoped; never query by request_key alone. */
    java.util.Optional<SalesOrder> findByRequestKeyAndCreatedByUserId(String requestKey, Long createdByUserId);
}
