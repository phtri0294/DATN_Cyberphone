package cyberphone.com.account.service.impl;

import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.entity.Role;
import cyberphone.com.account.entity.UserRole;
import cyberphone.com.account.repository.AppUserRepository;
import cyberphone.com.account.repository.RoleRepository;
import cyberphone.com.account.repository.UserRoleRepository;
import cyberphone.com.account.service.AdminUserService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminUserServiceImpl implements AdminUserService {
    private final AppUserRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository assignments;
    private final EntityManager entityManager;

    public AdminUserServiceImpl(AppUserRepository users, RoleRepository roles,
            UserRoleRepository assignments, EntityManager entityManager) {
        this.users = users;
        this.roles = roles;
        this.assignments = assignments;
        this.entityManager = entityManager;
    }

    private UserData data(AppUser user) {
        List<String> codes = assignments.findAllByUserId(user.getId()).stream()
                .filter(assignment -> assignment.getRoleIdRef() != null)
                .map(assignment -> assignment.getRoleIdRef().getCode()).distinct().sorted().toList();
        return new UserData(user.getId(), user.getUsername(), user.getEmail(), user.getFullName(),
                user.getPhone(), user.getStatus(), codes);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserData> list(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return users.findAll(PageRequest.of(page, size, Sort.by("id"))).map(this::data);
    }

    @Override
    @Transactional(readOnly = true)
    public UserData one(long id) {
        if (id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return data(users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listRoles() {
        return roles.findAll(Sort.by("id")).stream()
                .map(role -> Map.<String, Object>of("id", role.getId(), "code", role.getCode(), "name", role.getName()))
                .toList();
    }

    @Override
    @Transactional
    public UserData status(long actor, long id, StatusInput input) {
        if (input == null || !List.of("ACTIVE", "DISABLED").contains(input.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (id == actor) throw new ResponseStatusException(HttpStatus.CONFLICT);
        AppUser user = lock(id);
        user.setStatus(input.status());
        user.setRoleVersion(user.getRoleVersion() + 1);
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        users.saveAndFlush(user);
        return data(user);
    }

    @Override
    @Transactional
    public UserData roles(long actor, long id, RolesInput input) {
        if (id == actor) throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (input == null || input.codes() == null || input.codes().isEmpty() || input.codes().size() > 8)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        AppUser user = lock(id);
        Set<String> codes = new HashSet<>(input.codes());
        if (codes.size() != input.codes().size()
                || codes.stream().anyMatch(code -> code == null || !code.matches("[A-Z_]{2,30}")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        List<Role> selected = new ArrayList<>();
        for (String code : codes)
            selected.add(roles.findByCode(code).orElseThrow(
                    () -> new ResponseStatusException(HttpStatus.BAD_REQUEST)));
        assignments.deleteByUserId(id);
        assignments.flush();
        for (Role role : selected)
            assignments.save(UserRole.create(id, role.getId(), actor, LocalDateTime.now(ZoneOffset.UTC)));
        assignments.flush();
        user.setRoleVersion(user.getRoleVersion() + 1);
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        users.saveAndFlush(user);
        return data(user);
    }

    private AppUser lock(long id) {
        if (id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        AppUser user = entityManager.find(AppUser.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (user.getRoleVersion() == null || user.getRoleVersion() == Integer.MAX_VALUE)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return user;
    }
}
