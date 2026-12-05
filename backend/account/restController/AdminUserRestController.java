package cyberphone.com.account.restController;

import cyberphone.com.account.service.AdminUserService;
import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.AdminUserService.*;
import java.util.*;
import cyberphone.com.common.dto.Envelope;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminUserRestController {
    private final RequestAccess access; private final AdminUserService admin;
    public AdminUserRestController(RequestAccess access,AdminUserService admin){this.access=access;this.admin=admin;}
    private long guard(String header){return access.requirePermission(header,"USER_MANAGE");}
    @GetMapping("/roles") public Envelope<List<Map<String,Object>>> roles(@RequestHeader(value="Authorization",required=false)String a){guard(a);return new Envelope<>(admin.listRoles());}
    @GetMapping("/users") public Envelope<Page<UserData>> users(@RequestHeader(value="Authorization",required=false)String a,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){guard(a);return new Envelope<>(admin.list(page,size));}
    @GetMapping("/users/{userId}") public Envelope<UserData> user(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long userId){guard(a);return new Envelope<>(admin.one(userId));}
    @PutMapping("/users/{userId}/roles") public Envelope<UserData> roles(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long userId,@RequestBody RolesInput req){long actor=guard(a);return new Envelope<>(admin.roles(actor,userId,req));}
    @PatchMapping("/users/{userId}/status") public Envelope<UserData> status(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long userId,@RequestBody StatusInput req){long actor=guard(a);return new Envelope<>(admin.status(actor,userId,req));}
}
