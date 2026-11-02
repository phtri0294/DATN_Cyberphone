package vn.cyberphone.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.cyberphone.entity.User;

/**
 * Task: S2-01 / S2-02 | Gia + Trí
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCaseOrEmailIgnoreCase(
            String username,
            String email
    );

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);
}