package cyberphone.com.order.service;

import cyberphone.com.order.dto.CheckoutReadinessData;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * Read-only eligibility PREVIEW. Uses the verified Access JWT principal from an
 * upstream integration, never a userId supplied in HTTP JSON. No HTTP mapping.
 * A real Checkout transaction MUST repeat role, price, stock and coupon checks
 * while locking inventory and using order idempotency in the same DB transaction.
 */
public interface SelfCheckoutReadinessService {
    CheckoutReadinessData inspectForVerifiedSelf(AccessRequestGate.Principal verifiedPrincipal);
}
