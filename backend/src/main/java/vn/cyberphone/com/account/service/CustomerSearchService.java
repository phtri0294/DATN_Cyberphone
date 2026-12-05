package cyberphone.com.account.service;

import java.util.List;

public interface CustomerSearchService {
    record CustomerItem(String customerId, String displayName, String currentTier) {}

    record CustomerPage(List<CustomerItem> items, int page, int size, boolean hasNext) {}

    CustomerPage search(String rawPrefix, int page, int size);
}
