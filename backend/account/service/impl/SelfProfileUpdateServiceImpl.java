package cyberphone.com.account.service.impl;

import cyberphone.com.account.entity.AppUser;
import cyberphone.com.account.repository.AppUserRepository;
import cyberphone.com.account.service.SelfProfileUpdateService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SelfProfileUpdateServiceImpl implements SelfProfileUpdateService {
    private final AppUserRepository users;
    private final EntityManager em;

    public SelfProfileUpdateServiceImpl(AppUserRepository users, EntityManager em) {
        this.users = users;
        this.em = em;
    }

    @Override
    @Transactional
    public PublicProfile update(long actor, Update value) {
        if (value == null || (value.fullName() == null && value.phone() == null))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        AppUser user = em.find(AppUser.class, actor, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || !"ACTIVE".equals(user.getStatus()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (value.fullName() != null) {
            if (value.fullName().isBlank() || value.fullName().length() > 150)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            user.setFullName(value.fullName().trim());
        }
        if (value.phone() != null) {
            if (!value.phone().isBlank() && !value.phone().matches("[0-9+() .-]{7,20}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            user.setPhone(value.phone());
        }
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        users.saveAndFlush(user);
        return new PublicProfile(user.getId(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getPhone());
    }
}
