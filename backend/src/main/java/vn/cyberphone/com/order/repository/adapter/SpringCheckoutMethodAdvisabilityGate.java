package cyberphone.com.order.repository.adapter;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;
import org.springframework.aop.Advisor;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.support.AopUtils;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import cyberphone.com.order.dto.CheckoutWireRequest;
import cyberphone.com.order.service.CheckoutAtomicSubmitService;
import cyberphone.com.order.service.CheckoutTransactionBeanNames;
import cyberphone.com.order.service.CheckoutTransactionalAopGate;
import cyberphone.com.order.service.impl.CheckoutAtomicSubmitServiceImpl;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0059 fail-closed STATIC Spring AOP eligibility check for exactly submit().
 * Requires exactly one TransactionInterceptor entry in the submitter proxy chain.
 * Its PointcutAdvisor must statically match the
 * method AND the interceptor's TransactionAttributeSource resolves the expected
 * REQUIRED, write-enabled, named transaction manager.  Generic Advisor presence,
 * runtime/argument-dependent matchers, missing attribute source and wrong target
 * type are NOT sufficient.  This does NOT prove invocation or physical JPA JOIN.
 * No HTTP / SQL / persistence write is exposed by this class.
 */
public final class SpringCheckoutMethodAdvisabilityGate implements CheckoutTransactionalAopGate {
    private final CheckoutAtomicSubmitService springManagedSubmitter;
    private final CheckoutTransactionalAopGate legacyProxyMetadataGate;

    public SpringCheckoutMethodAdvisabilityGate(CheckoutAtomicSubmitService springManagedSubmitter) {
        this.springManagedSubmitter = Objects.requireNonNull(springManagedSubmitter, "Spring-managed Checkout submitter");
        this.legacyProxyMetadataGate = new SpringCheckoutTransactionalAopGate(springManagedSubmitter);
    }

    @Override
    public void requireTransactionalSubmitProxy() {
        // Preserve all CODE0056 checks before the stricter method-level check.
        legacyProxyMetadataGate.requireTransactionalSubmitProxy();
        if (!(springManagedSubmitter instanceof Advised advised)) {
            throw new IllegalStateException("Checkout AOP advisor chain unavailable");
        }
        Class<?> targetType = AopUtils.getTargetClass(springManagedSubmitter);
        if (targetType == null || !CheckoutAtomicSubmitServiceImpl.class.isAssignableFrom(targetType)) {
            throw new IllegalStateException("Checkout target class mismatch");
        }
        Method method = dispatchMethod(targetType);
        boolean verified = false;
        for (Advisor advisor : advised.getAdvisors()) {
            if (advisor == null) {
                throw new IllegalStateException("Invalid Checkout advisor chain");
            }
            if (!(advisor.getAdvice() instanceof TransactionInterceptor interceptor)) {
                continue;
            }
            if (verified) {
                throw new IllegalStateException("Multiple Checkout transaction advisors");
            }
            if (!(advisor instanceof PointcutAdvisor pointcutAdvisor)
                    || !matchesSubmit(pointcutAdvisor, interceptor, method, targetType)) {
                throw new IllegalStateException("Checkout submit transaction advisor not verified");
            }
            verified = true;
        }
        if (!verified) {
            throw new IllegalStateException("Checkout submit transaction advisor missing");
        }
    }

    private boolean matchesSubmit(PointcutAdvisor advisor, TransactionInterceptor interceptor,
            Method method, Class<?> targetType) {
        Pointcut pointcut = advisor.getPointcut();
        if (pointcut == null || pointcut.getClassFilter() == null
                || !pointcut.getClassFilter().matches(targetType)) {
            return false;
        }
        MethodMatcher matcher = pointcut.getMethodMatcher();
        if (matcher == null || matcher.isRuntime() || !matcher.matches(method, targetType)) {
            return false;
        }
        TransactionAttributeSource source = interceptor.getTransactionAttributeSource();
        if (source == null) {
            return false;
        }
        TransactionAttribute attribute = source.getTransactionAttribute(method, targetType);
        return attribute != null
                && CheckoutTransactionBeanNames.MANAGER.equals(attribute.getQualifier())
                && !attribute.isReadOnly()
                && attribute.getPropagationBehavior() == TransactionDefinition.PROPAGATION_REQUIRED;
    }

    private Method dispatchMethod(Class<?> targetType) {
        try {
            Class<?>[] parameters = {AccessRequestGate.Principal.class, CheckoutWireRequest.class};
            if (Proxy.isProxyClass(springManagedSubmitter.getClass())) {
                Method contract = CheckoutAtomicSubmitService.class.getMethod("submit", parameters);
                for (Class<?> proxyInterface : springManagedSubmitter.getClass().getInterfaces()) {
                    for (Method candidate : proxyInterface.getMethods()) {
                        if (candidate.getName().equals(contract.getName())
                                && Arrays.equals(candidate.getParameterTypes(), parameters)
                                && !Modifier.isStatic(candidate.getModifiers())
                                && !candidate.equals(contract)) {
                            throw new IllegalStateException("Ambiguous Checkout proxy method declaration");
                        }
                    }
                }
                return contract;
            }
            Method implementation = targetType.getMethod("submit", parameters);
            if (Modifier.isFinal(implementation.getModifiers())) {
                throw new IllegalStateException("Class proxy cannot intercept final Checkout submit");
            }
            return implementation;
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException("Checkout submit signature unverified", ex);
        }
    }
}
