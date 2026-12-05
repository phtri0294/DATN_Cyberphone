package cyberphone.com.payment.repository;

import cyberphone.com.payment.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface RefundRepository extends JpaRepository<Refund, Long> {
    @Query("select r.id as id, r.refundCode as refundCode, r.orderId as orderId, "
            + "r.paymentTransactionId as paymentTransactionId, r.refundReason as refundReason, "
            + "r.status as status, r.requestedAmount as requestedAmount, "
            + "r.approvedAmount as approvedAmount, r.executedAmount as executedAmount, "
            + "r.createdAt as createdAt, r.dueAt as dueAt from Refund r")
    Page<RefundReadProjection> findAllReadProjection(Pageable pageable);

    @Query("select r.id as id, r.refundCode as refundCode, r.orderId as orderId, "
            + "r.paymentTransactionId as paymentTransactionId, r.refundReason as refundReason, "
            + "r.status as status, r.requestedAmount as requestedAmount, "
            + "r.approvedAmount as approvedAmount, r.executedAmount as executedAmount, "
            + "r.createdAt as createdAt, r.dueAt as dueAt from Refund r where r.id = :id")
    Optional<RefundReadProjection> findReadProjectionById(@Param("id") Long id);
}
