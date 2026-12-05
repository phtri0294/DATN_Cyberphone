package cyberphone.com.account.repository;

import cyberphone.com.account.entity.RolePermission;
import cyberphone.com.account.entity.id.RolePermissionId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
    List<RolePermission> findAllByRoleId(Long roleId);
    List<RolePermission> findAllByRoleIdIn(Collection<Long> roleIds);
    Optional<RolePermission> findByRoleIdAndPermissionCode(Long roleId, String permissionCode);
    boolean existsByRoleIdInAndPermissionCodeAndGrantedTrue(Collection<Long> roleIds, String permissionCode);
}
