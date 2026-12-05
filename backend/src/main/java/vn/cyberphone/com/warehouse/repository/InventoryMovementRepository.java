package cyberphone.com.warehouse.repository;

import cyberphone.com.warehouse.entity.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    /** Candidate exact-key lookup; unique index UX_InventoryMovement_event_key in fresh DB. */
    java.util.Optional<InventoryMovement> findByEventKey(String eventKey);
    Page<InventoryMovement> findByVariantId(Long variantId, Pageable pageable);
    Page<InventoryMovement> findByDeviceUnitId(Long deviceUnitId, Pageable pageable);
}
