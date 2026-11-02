package vn.cyberphone.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.cyberphone.entity.Category;

/**
 * Task: S2-07 | Tuấn
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByActiveTrueOrderByNameAsc();

    List<Category> findAllByOrderByIdDesc();

    boolean existsByNameIgnoreCase(String name);
}