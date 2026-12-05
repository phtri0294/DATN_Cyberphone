package cyberphone.com.catalog.restController;


import cyberphone.com.catalog.service.PublicProductListService;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** CODE0018 PUB-R02 controller candidate; allowed filters only, fail closed on unknown query. */
@RestController
public final class PublicProductListRestController {
    public record Meta(String requestId) { }
    public record Success(PublicProductListService.PageData data,Meta meta) { }
    private static final Set<String> FIELDS=Set.of("page","size","keyword","categoryId","productType","brandName","sort");
    private final PublicProductListService products;
    public PublicProductListRestController(PublicProductListService products){this.products=Objects.requireNonNull(products);}
    @GetMapping("/api/v1/products")
    public ResponseEntity<?> getProducts(@RequestParam Map<String,String> parameters){
        try {
            if(parameters==null || !FIELDS.containsAll(parameters.keySet()))return ResponseEntity.status(400).build();
            PublicProductListService.Query query=new PublicProductListService.Query(
                    parseInt(parameters.get("page"),1),parseInt(parameters.get("size"),20),
                    parameters.get("keyword"),parseLong(parameters.get("categoryId")),
                    parameters.get("productType"),parameters.get("brandName"),parameters.get("sort"));
            return ResponseEntity.ok(new Success(products.list(query),new Meta(UUID.randomUUID().toString())));
        } catch(IllegalArgumentException invalid){return ResponseEntity.status(400).build();}
        catch(RuntimeException unavailable){return ResponseEntity.status(500).build();}
    }
    private static int parseInt(String raw,int def){
        if(raw==null)return def;
        if(!raw.matches("[0-9]{1,10}"))throw new IllegalArgumentException("invalid number");
        long number=Long.parseLong(raw);
        if(number<1 || number>Integer.MAX_VALUE)throw new IllegalArgumentException("number out of range");
        return (int)number;
    }
    private static Long parseLong(String raw){
        if(raw==null)return null;
        if(!raw.matches("[0-9]{1,19}"))throw new IllegalArgumentException("invalid id");
        long number=Long.parseLong(raw);
        if(number<1)throw new IllegalArgumentException("invalid id");
        return number;
    }
}
