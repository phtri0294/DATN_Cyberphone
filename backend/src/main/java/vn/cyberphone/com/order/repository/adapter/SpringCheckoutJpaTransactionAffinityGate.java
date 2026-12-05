package cyberphone.com.order.repository.adapter;

import java.util.Objects;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import cyberphone.com.order.service.CheckoutJpaTransactionAffinityGate;

/**
 * CODE0054 internal manager-affinity candidate, fail-closed for non-JPA managers,
 * multiple/mismatched EntityManagerFactory objects, or unbound JPA context.
 * This checks Spring declarations/context; only real integration can prove that
 * every involved @Transactional service/repository shares this manager.
 */
public final class SpringCheckoutJpaTransactionAffinityGate
        implements CheckoutJpaTransactionAffinityGate {
    private final PlatformTransactionManager manager;
    private final EntityManagerFactory expectedFactory;

    public SpringCheckoutJpaTransactionAffinityGate(
            PlatformTransactionManager manager, EntityManagerFactory expectedFactory) {
        this.manager = Objects.requireNonNull(manager, "trusted transaction manager");
        this.expectedFactory = Objects.requireNonNull(expectedFactory, "JPA EntityManagerFactory");
    }

    @Override public void requireCompatibleManager() {
        if (!(manager instanceof JpaTransactionManager jpa)
                || jpa.getEntityManagerFactory() != expectedFactory) {
            throw new IllegalStateException("Checkout requires the matching JpaTransactionManager");
        }
    }

    @Override public void requireJoinedJpaContext() {
        requireCompatibleManager();
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.hasResource(expectedFactory)) {
            throw new IllegalStateException("Checkout requires an active EMF-bound JPA transaction");
        }
    }
}
