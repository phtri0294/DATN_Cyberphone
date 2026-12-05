package cyberphone.com.order.service;

/**
 * CODE0054 internal fail-closed gate for the *chosen JPA transaction manager*.
 * This is NOT proof that a @Transactional proxy joined: JpaCheckoutAtomicStore
 * independently requires its EntityManager to be joined before any write.
 */
public interface CheckoutJpaTransactionAffinityGate {
    /** Before getTransaction(): require intended JPA manager / EntityManagerFactory. */
    void requireCompatibleManager();

    /** After getTransaction(): require an actual JPA-bound Spring context. */
    void requireJoinedJpaContext();

    /**
     * Legacy offline-test compatibility ONLY. Production bean MUST supply the
     * verified SpringJpa gate. Never treat this as a security/transaction proof.
     */
    @Deprecated(since = "CODE0054")
    static CheckoutJpaTransactionAffinityGate uncheckedLegacyStub() {
        return new CheckoutJpaTransactionAffinityGate() {
            @Override public void requireCompatibleManager() { }
            @Override public void requireJoinedJpaContext() { }
        };
    }
}
