package cyberphone.com.catalog.restController;


import cyberphone.com.catalog.service.PublicVariantService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** CODE0016 candidate PUBLIC GET /api/v1/variants/{variantId}. */
@RestController
public final class PublicVariantRestController {
    public record Meta(String requestId) { }
    public record Success(PublicVariantService.PublicVariant data, Meta meta) { }
    private final PublicVariantService service;
    public PublicVariantRestController(PublicVariantService service) { this.service=Objects.requireNonNull(service); }
    @GetMapping("/api/v1/variants/{variantId}")
    public ResponseEntity<?> getVariant(@PathVariable("variantId") String variantId) {
        final long id;
        try {
            if (variantId==null || !variantId.matches("[0-9]{1,19}")) return ResponseEntity.status(400).build();
            id=Long.parseLong(variantId);
            if (id <= 0) return ResponseEntity.status(400).build();
        } catch (NumberFormatException invalid) {return ResponseEntity.status(400).build();}
        try {
            return ResponseEntity.ok(new Success(service.get(id),new Meta(UUID.randomUUID().toString())));
        } catch (PublicVariantService.NotFound notFound) {
            return ResponseEntity.status(404).build();
        } catch (RuntimeException unavailable) {
            return ResponseEntity.status(500).build();
        }
    }
}
