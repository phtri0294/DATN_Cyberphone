package cyberphone.com.account.service.impl;

import cyberphone.com.account.repository.CustomerRepository;
import cyberphone.com.account.repository.CustomerSearchProjection;
import cyberphone.com.account.service.CustomerSearchService;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Minimal, bounded staff customer lookup candidate. */
@Service
public class CustomerSearchServiceImpl implements CustomerSearchService {
    private static final Set<String> TIERS = Set.of("NORMAL", "THAN_THIET", "VIP");

    private final CustomerRepository customers;
    private final boolean enabled;

    public CustomerSearchServiceImpl(CustomerRepository customers,
            @Value("${cyberphone.sprint5.customer-search-enabled:false}") boolean enabled) {
        this.customers = customers;
        this.enabled = enabled;
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerPage search(String rawPrefix, int page, int size) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Customer search is disabled pending contract review");
        if (rawPrefix == null || page < 0 || page > 100000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String prefix = rawPrefix.strip();
        if (prefix.length() < 2 || prefix.length() > 100
                || prefix.codePoints().anyMatch(Character::isISOControl))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Search prefix must contain 2 to 100 printable characters");

        Pageable pageable = PageRequest.of(page, size, Sort.unsorted());
        Slice<CustomerSearchProjection> result = customers.findByFullNameStartingWithIgnoreCaseOrderByFullNameAscIdAsc(
                prefix, pageable);
        var items = result.getContent().stream().map(customer -> {
            String tier = customer.getManualTierOverride() == null
                    ? customer.getAutoTier() : customer.getManualTierOverride();
            if (customer.getId() == null || customer.getFullName() == null || !TIERS.contains(tier))
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Customer search encountered an invalid profile");
            return new CustomerItem(Long.toString(customer.getId()), customer.getFullName(), tier);
        }).toList();
        return new CustomerPage(items, result.getNumber(), result.getSize(), result.hasNext());
    }
}
