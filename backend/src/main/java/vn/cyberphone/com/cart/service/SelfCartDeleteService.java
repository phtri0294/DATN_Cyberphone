package cyberphone.com.cart.service;

import cyberphone.com.security.integration.AccessRequestGate;

/** RC-10 candidate. Remove ONLY a verified principal's CartItem; repeat-delete is success. */
public interface SelfCartDeleteService {
    @FunctionalInterface interface OwnLineDeleter {
        long deleteOwnLine(long verifiedUserId, long variantId);
    }
    final class Forbidden extends SecurityException {
        public Forbidden() { super("active role assignment required"); }
    }
    void deleteForVerifiedSelf(AccessRequestGate.Principal principal, long variantId);
}
