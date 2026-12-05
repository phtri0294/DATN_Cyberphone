package cyberphone.com.order.service;

/** Enforces that any failed/ambiguous order write is finished BEFORE replay lookup. */
@FunctionalInterface
public interface CheckoutRecoveryTransactionGate {
    /** Fails closed if invoked within any still-active Spring transaction/synchronization. */
    void requireOutsideTransaction();
}
