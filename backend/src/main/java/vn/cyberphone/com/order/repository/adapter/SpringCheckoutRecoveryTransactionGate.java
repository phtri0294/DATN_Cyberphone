package cyberphone.com.order.repository.adapter;

import org.springframework.transaction.support.TransactionSynchronizationManager;
import cyberphone.com.order.service.CheckoutRecoveryTransactionGate;

/** CODE0037: no database read inside a failed/pending transaction. */
public final class SpringCheckoutRecoveryTransactionGate implements CheckoutRecoveryTransactionGate {
    @Override public void requireOutsideTransaction() {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isSynchronizationActive())
            throw new IllegalStateException("Checkout recovery requires completed/closed previous transaction");
    }
}
