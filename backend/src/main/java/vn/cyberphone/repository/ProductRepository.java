package vn.cyberphone.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import vn.cyberphone.entity.Product;

/**
 * Task: S2-05 / S2-06 | Dũng
 */
public interface ProductRepository
        extends JpaRepository<Product, Long>,
                JpaSpecificationExecutor<Product> {

}