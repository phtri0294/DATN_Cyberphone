package cyberphone.com.cart.repository.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import cyberphone.com.account.entity.AppUser;
import cyberphone.com.cart.service.CartUserWriteLock;

/** Shared PUT/DELETE JPA AppUser lock; no JPQL/JDBC. Requires outer write transaction. */
public final class JpaCartUserWriteLock implements CartUserWriteLock {
    private final EntityManager entityManager;
    public JpaCartUserWriteLock(EntityManager entityManager) {
        this.entityManager=Objects.requireNonNull(entityManager);
    }
    @Override public boolean lockExistingActiveUser(long verifiedUserId) {
        if (verifiedUserId<=0) throw new IllegalArgumentException("invalid principal");
        AppUser user=entityManager.find(AppUser.class,verifiedUserId,LockModeType.PESSIMISTIC_WRITE);
        return user!=null && "ACTIVE".equals(user.getStatus());
    }
}
