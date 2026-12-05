package cyberphone.com.order.service;

/**
 * CODE0055 DORMANT Checkout transaction wiring contract.
 * These are *Spring bean names*, not DB object names or runtime evidence.
 * Both the outer programmatic transaction and @Transactional(REQUIRED)
 * submission must resolve the same named JPA manager; actual AOP participation
 * and SQL Server COMMIT remain subject to integration tests.
 */
public final class CheckoutTransactionBeanNames {
    public static final String MANAGER = "transactionManager";
    public static final String ENTITY_MANAGER_FACTORY = "entityManagerFactory";

    private CheckoutTransactionBeanNames() { }
}
