package cyberphone.com.cart.service;

/**
 * Shared Cart mutation boundary: every Cart writer must lock the authenticated
 * AppUser row before checking current CUSTOMER role or mutating cart rows.
 *
 * Contract: call inside the SAME outer @Transactional service method as the
 * subsequent read/write; PESSIMISTIC_WRITE is released by the DB transaction.
 * This is a design contract, NOT proof of SQL Server isolation or lock behavior.
 * A false return means missing/inactive account; caller must fail closed.
 */
@FunctionalInterface
public interface CartUserWriteLock {
    boolean lockExistingActiveUser(long verifiedUserId);
}
