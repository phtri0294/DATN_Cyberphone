package cyberphone.com.account.service;

import cyberphone.com.account.entity.*;
import cyberphone.com.account.repository.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One-time explicitly opted-in local bootstrap. NEVER creates a default password. */
@Service
public class LocalAdminBootstrapService {
    private final AuthService auth;private final AppUserRepository users;
    private final RoleRepository roles;private final UserRoleRepository grants;
    public LocalAdminBootstrapService(AuthService auth,AppUserRepository users,
            RoleRepository roles,UserRoleRepository grants){this.auth=auth;this.users=users;this.roles=roles;this.grants=grants;}
    @Transactional public void bootstrap(String username,String email,String password){
        Role admin=roles.findByCode("ADMIN").orElseThrow(()->new IllegalStateException("Run CODE0072 migration to seed ADMIN role first"));
        if(!grants.findAllByRoleId(admin.getId()).isEmpty())
            throw new IllegalStateException("An ADMIN role is already assigned; refusing second bootstrap");
        if(users.findByUsernameIgnoreCase(username).isPresent()||users.findByEmailIgnoreCase(email).isPresent())
            throw new IllegalStateException("Refusing to elevate an existing account");
        long id=auth.register(new AuthService.Register(username,email,password,"Local Demo Admin",null));
        grants.save(UserRole.create(id,admin.getId(),null,LocalDateTime.now(ZoneOffset.UTC)));
        AppUser user=users.findById(id).orElseThrow();user.setRoleVersion(user.getRoleVersion()+1);
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));users.saveAndFlush(user);
    }
}
