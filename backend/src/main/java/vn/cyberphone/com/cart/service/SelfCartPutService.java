package cyberphone.com.cart.service;

import cyberphone.com.security.integration.AccessRequestGate;

/** RC-09 code candidate: self-only quantity upsert, never reserves inventory. */
public interface SelfCartPutService {
    /** Compatibility alias; CODE0029 services use the shared CartUserWriteLock port. */
    @Deprecated
    @FunctionalInterface interface OwnUserRowLocker extends CartUserWriteLock { }
    /** Executes a single owner-scoped derived-JPA upsert; CartItem PK is sequence-backed. */
    @FunctionalInterface interface OwnLineUpserter { void upsert(long trustedUserId, long variantId, int quantity); }
    record UpdatedLine(String variantId, int quantity) { }
    final class Forbidden extends SecurityException { public Forbidden() { super("active role assignment required"); } }
    UpdatedLine putForVerifiedSelf(AccessRequestGate.Principal principal, long variantId, int quantity);
}
