package cyberphone.com.account.repository;

/** Closed projection for staff search; contact columns are never selected. */
public interface CustomerSearchProjection {
    Long getId();
    String getFullName();
    String getAutoTier();
    String getManualTierOverride();
}
