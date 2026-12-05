package cyberphone.com.warehouse.repository;

import cyberphone.com.warehouse.entity.StockReceiptDevice;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface StockReceiptDeviceRepository extends JpaRepository<StockReceiptDevice, Long> {
    java.util.List<StockReceiptDevice> findByReceiptItemIdIn(java.util.Collection<Long> ids);
}
