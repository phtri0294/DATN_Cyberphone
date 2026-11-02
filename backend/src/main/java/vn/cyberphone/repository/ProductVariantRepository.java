package vn.cyberphone.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.cyberphone.entity.ProductVariant;

/**
 * Task: S2-05 / S2-08 | Dũng + Tuấn
 */
public interface ProductVariantRepository
        extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);

    boolean existsBySkuIgnoreCase(String sku);
}