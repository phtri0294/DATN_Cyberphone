package cyberphone.com.account.service;

public interface SelfProfileUpdateService {
    record Update(String fullName, String phone) {}

    record PublicProfile(long id, String username, String email, String fullName, String phone) {}

    PublicProfile update(long actor, Update value);
}
