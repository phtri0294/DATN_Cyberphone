package cyberphone.com.account.service.impl;

import cyberphone.com.account.entity.Customer;
import cyberphone.com.account.repository.CustomerRepository;
import cyberphone.com.account.service.TierReadService;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Self-scoped read candidate only; tier calculation and override are separate workflows. */
@Service
public class TierReadServiceImpl implements TierReadService {
    private static final Set<String> TIERS = Set.of("NORMAL", "THAN_THIET", "VIP");

    private final CustomerRepository customers;
    private final boolean enabled;

    public TierReadServiceImpl(CustomerRepository customers,
            @Value("${cyberphone.sprint5.tier-read-enabled:false}") boolean enabled) {
        this.customers = customers;
        this.enabled = enabled;
    }

    @Override
    @Transactional(readOnly = true)
    public Tier forSelf(long userId) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Customer tier reads are disabled pending Sprint 5 contract review");
        if (userId <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        Customer customer = customers.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String effectiveTier = customer.getManualTierOverride() == null
                ? customer.getAutoTier() : customer.getManualTierOverride();
        if (!TIERS.contains(effectiveTier))
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Customer tier data is not in a recognized state");
        return new Tier(effectiveTier);
    }
}
