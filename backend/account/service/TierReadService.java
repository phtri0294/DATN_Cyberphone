package cyberphone.com.account.service;

public interface TierReadService {
    record Tier(String tier) {}

    Tier forSelf(long userId);
}
