package cyberphone.com.cart.service;

import java.util.Objects;
import cyberphone.com.security.integration.AccessRequestGate;

/** RC-09 policy/preflight for account-owned cart writes. The caller must recheck it in the write transaction. */
public final class SelfCartPutPreflightService {
    @FunctionalInterface public interface VariantStatusReader {
        VariantStatus read(long variantId);
    }
    public record VariantStatus(boolean exists, boolean variantActive, boolean productActive) { }
    public record PreparedPut(long verifiedUserId, long variantId, int quantity) { }
    public static final class Forbidden extends SecurityException { }
    public static final class VariantNotFound extends RuntimeException { }
    public static final class InactiveSkuOrProduct extends RuntimeException { }
    private final SelfCartReadService.CustomerRoleChecker roleChecker;
    private final VariantStatusReader catalog;
    public SelfCartPutPreflightService(SelfCartReadService.CustomerRoleChecker roleChecker,
                                       VariantStatusReader catalog) {
        this.roleChecker=Objects.requireNonNull(roleChecker);
        this.catalog=Objects.requireNonNull(catalog);
    }
    /** Only a trusted Principal; body has exactly quantity (1..20) validated before calling.
     * This is a non-durable plan, NOT authorization to upsert later without rechecking.
     */
    public PreparedPut prepare(AccessRequestGate.Principal principal, long variantId, int quantity) {
        Objects.requireNonNull(principal,"verified principal required");
        if (variantId<=0 || quantity<1 || quantity>20) throw new IllegalArgumentException("invalid cart item");
        long uid=principal.userId();
        if (!roleChecker.hasAnyAssignedRole(uid)) throw new Forbidden();
        VariantStatus found=Objects.requireNonNull(catalog.read(variantId),"missing catalog result");
        if (!found.exists()) throw new VariantNotFound();
        if (!found.variantActive() || !found.productActive()) throw new InactiveSkuOrProduct();
        return new PreparedPut(uid,variantId,quantity);
    }
}
