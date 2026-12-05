package cyberphone.com.warehouse.repository;

import cyberphone.com.warehouse.entity.StockReceiptItem;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Task S2-DB-01-PR-B | Planned writer Dung; reviewer Tri.
 * Candidate Spring Data repository. JPA runtime / DB queries NOT_RUN.
 * Entity PK type is derived from V3.6 Entity mapping, not V15.
 */
public interface StockReceiptItemRepository extends JpaRepository<StockReceiptItem, Long> {
    java.util.List<StockReceiptItem> findByReceiptIdOrderByIdAsc(Long receiptId);
}
