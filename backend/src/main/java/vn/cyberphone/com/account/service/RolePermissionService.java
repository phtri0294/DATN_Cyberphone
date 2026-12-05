package cyberphone.com.account.service;

import cyberphone.com.account.entity.Role;
import cyberphone.com.account.entity.RolePermission;
import cyberphone.com.account.repository.RolePermissionRepository;
import cyberphone.com.account.repository.RoleRepository;
import cyberphone.com.account.repository.UserRoleRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RolePermissionService {
    public record Definition(String id, String code, String name, String module) {}
    public record RoleView(long id, String code, String name) {}
    public record Matrix(List<RoleView> roles, List<Definition> permissions) {}
    public record Grant(String id, String code, String name, String module, boolean granted) {}
    public record Change(long roleId, String permissionId, boolean granted) {}

    private static final List<Definition> DEFINITIONS = List.of(
        new Definition("DASHBOARD_VIEW", "DASHBOARD_VIEW", "Xem tổng quan", "Tổng quan"),
        new Definition("REPORT_VIEW", "REPORT_VIEW", "Xem báo cáo", "Báo cáo"),
        new Definition("PAYMENT_VIEW", "PAYMENT_VIEW", "Xem thanh toán", "Đơn hàng"),
        new Definition("ORDER_VIEW", "ORDER_VIEW", "Xem và xử lý đơn hàng", "Đơn hàng"),
        new Definition("ORDER_MANAGE", "ORDER_MANAGE", "Thực hiện nghiệp vụ đơn hàng", "Đơn hàng"),
        new Definition("ORDER_CREATE", "ORDER_CREATE", "Tạo đơn hàng và checkout", "Đơn hàng"),
        new Definition("PAYMENT_MANAGE", "PAYMENT_MANAGE", "Xử lý nghiệp vụ thanh toán", "Đơn hàng"),
        new Definition("WAREHOUSE_VIEW", "WAREHOUSE_VIEW", "Xem kho", "Kho hàng"),
        new Definition("WAREHOUSE_MANAGE", "WAREHOUSE_MANAGE", "Thực hiện nghiệp vụ kho", "Kho hàng"),
        new Definition("PRODUCT_VIEW", "PRODUCT_VIEW", "Xem sản phẩm", "Danh mục"),
        new Definition("PRODUCT_CREATE", "PRODUCT_CREATE", "Tạo sản phẩm và SKU", "Danh mục"),
        new Definition("PRODUCT_UPDATE", "PRODUCT_UPDATE", "Sửa sản phẩm và SKU", "Danh mục"),
        new Definition("CATEGORY_VIEW", "CATEGORY_VIEW", "Xem danh mục", "Danh mục"),
        new Definition("CATEGORY_CREATE", "CATEGORY_CREATE", "Tạo danh mục", "Danh mục"),
        new Definition("CATEGORY_UPDATE", "CATEGORY_UPDATE", "Sửa danh mục", "Danh mục"),
        new Definition("CUSTOMER_VIEW", "CUSTOMER_VIEW", "Tra cứu khách hàng", "Khách hàng"),
        new Definition("USER_MANAGE", "USER_MANAGE", "Quản lý tài khoản và vai trò", "Quản trị hệ thống"),
        new Definition("PERMISSION_MANAGE", "PERMISSION_MANAGE", "Quản lý ma trận quyền", "Quản trị hệ thống"),
        new Definition("REVIEW_MODERATE", "REVIEW_MODERATE", "Duyệt đánh giá", "Cộng đồng"),
        new Definition("DISCOUNT_MANAGE", "DISCOUNT_MANAGE", "Quản lý mã giảm giá", "Bán hàng"),
        new Definition("FAVORITE_STATS", "FAVORITE_STATS", "Xem thống kê yêu thích", "Cộng đồng"),
        new Definition("IMAGE_MANAGE", "IMAGE_MANAGE", "Quản lý ảnh sản phẩm", "Danh mục"),
        new Definition("CHAT_SUPPORT", "CHAT_SUPPORT", "Hỗ trợ chat", "Cộng đồng")
    );
    private static final Map<String, Definition> BY_CODE = DEFINITIONS.stream()
            .collect(Collectors.toUnmodifiableMap(Definition::code, Function.identity()));

    private final RoleRepository roles;
    private final RolePermissionRepository grants;
    private final UserRoleRepository assignments;

    public RolePermissionService(RoleRepository roles, RolePermissionRepository grants, UserRoleRepository assignments) {
        this.roles = roles;
        this.grants = grants;
        this.assignments = assignments;
    }

    public static boolean knownPermission(String code) {
        return BY_CODE.containsKey(code);
    }

    @Transactional(readOnly = true)
    public Matrix matrix() {
        List<RoleView> roleViews = roles.findAll(org.springframework.data.domain.Sort.by("id")).stream()
                .map(role -> new RoleView(role.getId(), role.getCode(), role.getName())).toList();
        return new Matrix(roleViews, DEFINITIONS);
    }

    @Transactional(readOnly = true)
    public List<Grant> grants(long roleId) {
        requireRole(roleId);
        Set<String> enabled = grants.findAllByRoleId(roleId).stream()
                .filter(RolePermission::isGranted).map(RolePermission::getPermissionCode).collect(Collectors.toSet());
        return DEFINITIONS.stream().map(permission -> new Grant(permission.id(), permission.code(),
                permission.name(), permission.module(), enabled.contains(permission.code()))).toList();
    }

    @Transactional(readOnly = true)
    public List<String> permissionsForUser(long userId) {
        List<Long> roleIds = assignments.findAllByUserId(userId).stream()
                .filter(assignment -> assignment.getRoleId() != null)
                .map(assignment -> assignment.getRoleId()).distinct().toList();
        if (roleIds.isEmpty()) return List.of();
        return grants.findAllByRoleIdIn(roleIds).stream().filter(RolePermission::isGranted)
                .map(RolePermission::getPermissionCode).filter(BY_CODE::containsKey).distinct().sorted().toList();
    }

    @Transactional
    public void update(List<Change> changes) {
        if (changes == null || changes.isEmpty() || changes.size() > 200)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Set<String> seen = new HashSet<>();
        List<RolePermission> updates = new ArrayList<>();
        for (Change change : changes) {
            if (change == null || change.roleId() <= 0 || !BY_CODE.containsKey(change.permissionId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            Role role = requireRole(change.roleId());
            String key = change.roleId() + ":" + change.permissionId();
            if (!seen.add(key)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            if ("ADMIN".equals(role.getCode()) && "PERMISSION_MANAGE".equals(change.permissionId()) && !change.granted())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "ADMIN must retain permission management access");
            RolePermission grant = grants.findByRoleIdAndPermissionCode(change.roleId(), change.permissionId())
                    .orElseGet(() -> new RolePermission(change.roleId(), change.permissionId(), false));
            grant.setGranted(change.granted());
            updates.add(grant);
        }
        grants.saveAllAndFlush(updates);
    }

    private Role requireRole(long roleId) {
        if (roleId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return roles.findById(roleId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
