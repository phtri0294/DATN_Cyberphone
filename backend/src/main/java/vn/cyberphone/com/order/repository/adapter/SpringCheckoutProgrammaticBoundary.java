package cyberphone.com.order.repository.adapter;

import java.util.Objects;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import cyberphone.com.order.service.CheckoutProgrammaticTransactionSupervisor;
import cyberphone.com.order.service.CheckoutJpaTransactionAffinityGate;
import cyberphone.com.order.service.CheckoutTransactionalAopGate;

/**
 * CODE0052 DORMANT Spring adapter. All checkout writes must run inside this
 * programmatic boundary when/if enabled by a separately reviewed entry point.
 * Do not invoke through an existing @Transactional method; supervisor checks that.
 * Commit may throw AFTER SQL Server actually persisted the transaction.
 */
public final class SpringCheckoutProgrammaticBoundary
        implements CheckoutProgrammaticTransactionSupervisor.TransactionBoundary {
    private final PlatformTransactionManager manager;
    private final CheckoutJpaTransactionAffinityGate affinity;
    private final CheckoutTransactionalAopGate aopGate;
    /** Legacy tests only; production wiring MUST pass an explicit checked gate. */
    @Deprecated(since = "CODE0054")
    public SpringCheckoutProgrammaticBoundary(PlatformTransactionManager manager) {
        this(manager, CheckoutJpaTransactionAffinityGate.uncheckedLegacyStub());
    }
    @Deprecated(since = "CODE0056")
    public SpringCheckoutProgrammaticBoundary(PlatformTransactionManager manager,
            CheckoutJpaTransactionAffinityGate affinity) {
        this(manager, affinity, CheckoutTransactionalAopGate.uncheckedLegacyStub());
    }
    /** Production candidate must pass the Spring-managed submit bean's checked AOP gate. */
    public SpringCheckoutProgrammaticBoundary(PlatformTransactionManager manager,
            CheckoutJpaTransactionAffinityGate affinity, CheckoutTransactionalAopGate aopGate) {
        this.manager = Objects.requireNonNull(manager, "Spring transaction manager");
        this.affinity = Objects.requireNonNull(affinity, "JPA manager affinity gate");
        this.aopGate = Objects.requireNonNull(aopGate, "transactional proxy gate");
    }
    @Override public Scope begin() {
        // Reject before getTransaction() and ANY Checkout write when AOP was bypassed.
        aopGate.requireTransactionalSubmitProxy();
        // Never create a transaction using the wrong manager / EMF.
        affinity.requireCompatibleManager();
        DefaultTransactionDefinition settings = new DefaultTransactionDefinition();
        settings.setPropagationBehavior(DefaultTransactionDefinition.PROPAGATION_REQUIRES_NEW);
        settings.setReadOnly(false);
        settings.setName("cyberphone.internal.checkout.submitOnce");
        TransactionStatus status = manager.getTransaction(settings);
        // If the manager returned a status but did not bind the JPA resource,
        // roll back immediately. Never proceed to a checkout submit/write.
        try {
            affinity.requireJoinedJpaContext();
        } catch (RuntimeException | Error rejected) {
            try { if (!status.isCompleted()) manager.rollback(status); }
            catch (RuntimeException | Error cleanup) { rejected.addSuppressed(cleanup); }
            throw rejected;
        }
        return new Scope() {
            @Override public void commit() { manager.commit(status); }
            @Override public void rollback() { manager.rollback(status); }
            @Override public boolean isCompleted() { return status.isCompleted(); }
            @Override public cyberphone.com.order.service.CheckoutTransactionBoundaryStatePolicy.RollbackOnlyObservation
            rollbackOnlyObservation() {
                return status.isRollbackOnly()
                        ? cyberphone.com.order.service.CheckoutTransactionBoundaryStatePolicy.RollbackOnlyObservation.MARKED
                        : cyberphone.com.order.service.CheckoutTransactionBoundaryStatePolicy.RollbackOnlyObservation.NOT_MARKED;
            }
        };
    }
}
