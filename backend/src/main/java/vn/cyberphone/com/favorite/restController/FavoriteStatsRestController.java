package cyberphone.com.favorite.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.favorite.service.FavoriteStatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FavoriteStatsRestController {
    private final RequestAccess access;
    private final FavoriteStatsService stats;

    public FavoriteStatsRestController(RequestAccess access, FavoriteStatsService stats) {
        this.access = access;
        this.stats = stats;
    }

    @GetMapping("/api/v1/management/favorites")
    public Envelope<FavoriteStatsService.Page> list(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        access.requirePermission(authorization, "FAVORITE_STATS");
        return new Envelope<>(stats.list(page, size));
    }
}
