package cyberphone.com.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/** Enables scheduling only when one of the individually guarded Sprint 4 jobs is opted in. */
public class ScheduledJobsEnabledCondition implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        return context.getEnvironment().getProperty("cyberphone.sprint4.qr-expiry-enabled", Boolean.class, false)
                || context.getEnvironment().getProperty(
                        "cyberphone.sprint4.pickup-escalation-enabled", Boolean.class, false);
    }
}
