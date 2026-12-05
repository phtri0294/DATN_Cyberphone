package cyberphone.com.catalog.restController;

import cyberphone.com.common.dto.Envelope;
import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.catalog.service.CatalogManagementService;
import cyberphone.com.catalog.service.CatalogManagementService.*;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/management")
public class CatalogManagementRestController {
    private final RequestAccess access;private final CatalogManagementService catalog;
    public CatalogManagementRestController(RequestAccess access,CatalogManagementService catalog){this.access=access;this.catalog=catalog;}
    private void check(String authorization,String permission){access.requirePermission(authorization,permission);}
    @PostMapping("/categories") public ResponseEntity<?> addCategory(@RequestHeader(value="Authorization",required=false)String a,@RequestBody CategoryInput req){check(a,"CATEGORY_CREATE");return ResponseEntity.status(201).body(new Envelope<>(catalog.createCategory(req)));}
    @PatchMapping("/categories/{id}") public Envelope<Result> editCategory(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long id,@RequestBody CategoryInput req){check(a,"CATEGORY_UPDATE");return new Envelope<>(catalog.updateCategory(id,req));}
    @PostMapping("/products") public ResponseEntity<?> addProduct(@RequestHeader(value="Authorization",required=false)String a,@RequestBody ProductInput req){check(a,"PRODUCT_CREATE");return ResponseEntity.status(201).body(new Envelope<>(catalog.createProduct(req)));}
    @PatchMapping("/products/{id}") public Envelope<Result> editProduct(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long id,@RequestBody ProductInput req){check(a,"PRODUCT_UPDATE");return new Envelope<>(catalog.updateProduct(id,req));}
    @PostMapping("/products/{id}/variants") public ResponseEntity<?> addVariant(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long id,@RequestBody VariantInput req){check(a,"PRODUCT_CREATE");return ResponseEntity.status(201).body(new Envelope<>(catalog.createVariant(id,req)));}
    @PatchMapping("/variants/{variantId}") public Envelope<Result> editVariant(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long variantId,@RequestBody VariantInput req){check(a,"PRODUCT_UPDATE");return new Envelope<>(catalog.updateVariant(variantId,req));}
    @PutMapping("/variants/{variantId}/attributes") public Envelope<Result> replaceAttributes(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long variantId,@RequestBody List<AttributeInput> req){check(a,"PRODUCT_UPDATE");return new Envelope<>(catalog.replaceAttributes(variantId,req));}
    @GetMapping("/images") public Envelope<CatalogManagementService.ImagePage> images(@RequestHeader(value="Authorization",required=false)String a,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size){check(a,"IMAGE_MANAGE");return new Envelope<>(catalog.listImages(page,size));}
    @PostMapping("/products/{id}/images") public ResponseEntity<?> addImage(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long id,@RequestBody ImageInput req){check(a,"IMAGE_MANAGE");return ResponseEntity.status(201).body(new Envelope<>(catalog.addImage(id,req)));}
    @PostMapping("/variants/{variantId}/images") public ResponseEntity<?> addVariantImage(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long variantId,@RequestBody ImageInput req){check(a,"IMAGE_MANAGE");return ResponseEntity.status(201).body(new Envelope<>(catalog.addVariantImage(variantId,req)));}
    @PatchMapping("/images/{imageId}") public Envelope<Result> editImage(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long imageId,@RequestBody ImageInput req){check(a,"IMAGE_MANAGE");return new Envelope<>(catalog.updateImage(imageId,req));}
    @DeleteMapping("/images/{imageId}") public ResponseEntity<Void> deleteImage(@RequestHeader(value="Authorization",required=false)String a,@PathVariable long imageId){check(a,"IMAGE_MANAGE");catalog.deleteImage(imageId);return ResponseEntity.noContent().build();}
}
