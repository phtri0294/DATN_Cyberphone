package vn.cyberphone.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.cyberphone.entity.Role;

/**
 * Task: S2-01 / S2-03 | Gia + Trí
 */
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(String roleName);
}