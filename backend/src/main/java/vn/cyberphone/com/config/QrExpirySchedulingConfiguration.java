package cyberphone.com.config;

import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Scheduling infrastructure is present only when a default-off Sprint 4 job is explicitly enabled. */
@Configuration(proxyBeanMethods = false)
@Conditional(ScheduledJobsEnabledCondition.class)
@EnableScheduling
public class QrExpirySchedulingConfiguration {}
