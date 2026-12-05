package cyberphone.com.account.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.account.service.TierReadService;
import cyberphone.com.common.dto.Envelope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TierRestController {
    private final RequestAccess access;
    private final TierReadService tiers;

    public TierRestController(RequestAccess access, TierReadService tiers) {
        this.access = access;
        this.tiers = tiers;
    }

    @GetMapping("/api/v1/me/tier")
    public Envelope<TierReadService.Tier> myTier(
            @RequestHeader(value="Authorization", required=false) String token) {
        return new Envelope<>(tiers.forSelf(access.require(token, "CUSTOMER")));
    }
}
