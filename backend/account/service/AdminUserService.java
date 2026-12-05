package cyberphone.com.account.service;

import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

public interface AdminUserService {
    record UserData(long id, String username, String email, String fullName,
            String phone, String status, List<String> roles) {}

    record StatusInput(String status) {}

    record RolesInput(List<String> codes) {}

    Page<UserData> list(int page, int size);

    UserData one(long id);

    List<Map<String, Object>> listRoles();

    UserData status(long actor, long id, StatusInput input);

    UserData roles(long actor, long id, RolesInput input);
}
