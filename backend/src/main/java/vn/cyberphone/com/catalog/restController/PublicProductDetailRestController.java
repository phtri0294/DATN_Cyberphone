package cyberphone.com.catalog.restController;


import cyberphone.com.catalog.service.PublicProductDetailService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** CODE0017 candidate for approved GET /api/v1/products/{productId} PUB-R03. */
@RestController
public final class PublicProductDetailRestController {
    public record Meta(String requestId) { }
    public record Success(PublicProductDetailService.ProductDetail data, Meta meta) { }
    private final PublicProductDetailService service;
    public PublicProductDetailRestController(PublicProductDetailService service) {this.service=Objects.requireNonNull(service);}
    @GetMapping("/api/v1/products/{productId}")
    public ResponseEntity<?> getProduct(@PathVariable("productId") String rawId) {
        long id;
        try {
            if (rawId==null || !rawId.matches("[0-9]{1,19}")) return ResponseEntity.status(400).build();
            id=Long.parseLong(rawId);
            if (id<=0) return ResponseEntity.status(400).build();
        } catch(NumberFormatException invalid) { return ResponseEntity.status(400).build(); }
        try {
            return ResponseEntity.ok(new Success(service.get(id), new Meta(UUID.randomUUID().toString())));
        } catch(PublicProductDetailService.NotFound hidden) {
            return ResponseEntity.status(404).build();
        } catch(RuntimeException backend) {
            return ResponseEntity.status(500).build();
        }
    }
}
