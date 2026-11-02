package vn.cyberphone.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.cyberphone.entity.Customer;

/**
 * Task: S2-04 | Dũng
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUserId(Long userId);
}