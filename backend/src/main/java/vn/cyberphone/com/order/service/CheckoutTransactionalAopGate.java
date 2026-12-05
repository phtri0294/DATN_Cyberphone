package cyberphone.com.order.service;

/** CODE0056: internal fail-closed pre-BEGIN check for the actual Spring-managed
 * Checkout submit service. This cannot prove JPA/SQL Server transaction semantics.
 * An unchecked legacy gate is retained only for old offline callers; new wiring
 * MUST supply the Spring implementation. No HTTP endpoint is exposed.
 */
@FunctionalInterface
public interface CheckoutTransactionalAopGate {
    void requireTransactionalSubmitProxy();

    /** Deliberately NOT for production wiring. Keeps old constructors compatible. */
    @Deprecated(since = "CODE0056")
    static CheckoutTransactionalAopGate uncheckedLegacyStub() { return () -> { }; }
}
