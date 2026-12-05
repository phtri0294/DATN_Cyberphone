package cyberphone.com.order.repository.adapter;

import java.lang.reflect.Method;
import java.util.Objects;
import org.springframework.aop.Advisor;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.support.AopUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutAtomicSubmitService;
import cyberphone.com.order.service.CheckoutTransactionBeanNames;
import cyberphone.com.order.service.CheckoutTransactionalAopGate;
import cyberphone.com.order.service.impl.CheckoutAtomicSubmitServiceImpl;
import cyberphone.com.security.integration.AccessRequestGate;

/** CODE0056 internal pre-BEGIN AOP diagnostic. Inspects a Spring-managed submit
 * bean, NOT a manually constructed target object. Fail closed on JDK/CGLIB proxies
 * without TransactionInterceptor, other implementation types, or wrong annotation.
 * An advisor being present DOES NOT prove the SQL Server commit/flush semantics;
 * requires a real Spring integration test for actual invocation/REQUIRED join.
 */
public final class SpringCheckoutTransactionalAopGate implements CheckoutTransactionalAopGate {
    private final CheckoutAtomicSubmitService managedSubmitter;

    public SpringCheckoutTransactionalAopGate(CheckoutAtomicSubmitService managedSubmitter) {
        this.managedSubmitter = Objects.requireNonNull(managedSubmitter, "Spring-managed Checkout submit bean");
    }

    @Override public void requireTransactionalSubmitProxy() {
        if (!AopUtils.isAopProxy(managedSubmitter) || !(managedSubmitter instanceof Advised advised)) {
            throw new IllegalStateException("Checkout submit must be a Spring AOP proxy");
        }
        Class<?> targetType = AopUtils.getTargetClass(managedSubmitter);
        if (targetType == null || !CheckoutAtomicSubmitServiceImpl.class.isAssignableFrom(targetType)) {
            throw new IllegalStateException("Checkout proxy target type not verified");
        }
        boolean hasTransactionAdvice = false;
        for (Advisor advisor : advised.getAdvisors()) {
            if (advisor != null && advisor.getAdvice() instanceof TransactionInterceptor) {
                hasTransactionAdvice = true;
                break;
            }
        }
        if (!hasTransactionAdvice) {
            throw new IllegalStateException("Checkout proxy lacks Spring TransactionInterceptor");
        }
        // Inspect the concrete implementation's submit() annotation, not only
        // the interface: advisors may exist on a proxy but match OTHER methods.
        final Method implementation;
        try {
            implementation = targetType.getMethod("submit", AccessRequestGate.Principal.class,
                    CheckoutWireRequest.class);
        } catch (NoSuchMethodException invalidTarget) {
            throw new IllegalStateException("Checkout submit target method missing", invalidTarget);
        }
        Transactional tx = implementation.getAnnotation(Transactional.class);
        if (tx == null || !CheckoutTransactionBeanNames.MANAGER.equals(tx.transactionManager())
                || tx.readOnly() || tx.propagation() != Propagation.REQUIRED) {
            throw new IllegalStateException("Checkout submit transactional configuration not verified");
        }
    }
}
