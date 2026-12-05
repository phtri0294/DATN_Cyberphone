package cyberphone.com.catalog.service;

import cyberphone.com.catalog.entity.*;
import cyberphone.com.catalog.repository.*;
import cyberphone.com.common.service.IdSequence;
import cyberphone.com.common.service.IdSequence.Table;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogManagementService {
    public record CategoryInput(String name,String slug,Long parentId,String status) {}
    public record ProductInput(Long categoryId,String name,String slug,String productType,String brandName,String description,String status) {}
    public record VariantInput(String skuCode,String variantName,String variantSignature,BigDecimal price,BigDecimal salePrice,String status) {}
    public record ImageInput(Long variantId,String imageUrl,String altText,Integer sortOrder,Boolean isPrimary) {}
    public record ImageData(long id,long productId,Long variantId,String sku,String imageUrl,String altText,int sortOrder,boolean isPrimary) {}
    public record ImagePage(List<ImageData> items,int page,int size,long totalElements,int totalPages) {}
    public record AttributeInput(String code,String value) {}
    private final CategoryRepository categories; private final ProductRepository products;
    private final ProductVariantRepository variants;private final ProductImageRepository images;
    private final VariantAttributeRepository attributes;private final IdSequence ids;
    public CatalogManagementService(CategoryRepository c,ProductRepository p,ProductVariantRepository v,
           ProductImageRepository i,VariantAttributeRepository a,IdSequence ids) {
        this.categories=c;this.products=p;this.variants=v;this.images=i;this.attributes=a;this.ids=ids;
    }
    private static ResponseStatusException bad() {return new ResponseStatusException(HttpStatus.BAD_REQUEST);}
    private static <T> T needed(T value){if(value==null)throw bad();return value;}
    private static String text(String s,int max){if(s==null||s.isBlank()||s.length()>max||s.contains("\n")||s.contains("\r"))throw bad();return s.trim();}
    private static String slug(String s){s=text(s,220);if(!s.matches("[a-z0-9]+(?:-[a-z0-9]+)*"))throw bad();return s;}
    private static String status(String s){if(!List.of("ACTIVE","INACTIVE").contains(s))throw bad();return s;}
    private static LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
    private Category category(long id){return categories.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    private Product product(long id){return products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    private ProductVariant variant(long id){return variants.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    private ProductImage image(long id){return images.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    public record Result(long id) {}
    @Transactional public Result createCategory(CategoryInput data){needed(data);Category c=new Category();
        if(data.parentId()!=null)category(data.parentId());c.setId(ids.next(Table.CATEGORY));c.setParentId(data.parentId());
        c.setName(text(data.name(),120));c.setSlug(slug(data.slug()));c.setStatus("ACTIVE");c.setCreatedAt(now());
        categories.saveAndFlush(c);return new Result(c.getId());}
    @Transactional public Result updateCategory(long id,CategoryInput data){needed(data);Category c=category(id);
        if(data.name()!=null)c.setName(text(data.name(),120));if(data.slug()!=null)c.setSlug(slug(data.slug()));
        if(data.status()!=null)c.setStatus(status(data.status()));
        if(data.parentId()!=null){
            // Follow parents in bounded steps to prevent category cycles and broken navigation.
            Set<Long> visited=new HashSet<>();Long current=data.parentId();
            while(current!=null){
                if(current==id || !visited.add(current) || visited.size()>100)throw bad();
                current=category(current).getParentId();
            }
            c.setParentId(data.parentId());
        }
        categories.saveAndFlush(c);return new Result(id);}
    @Transactional public Result createProduct(ProductInput data){needed(data);category(needed(data.categoryId())); Product p=new Product();
        p.setId(ids.next(Table.PRODUCT));p.setCategoryId(data.categoryId());p.setName(text(data.name(),200));
        p.setSlug(slug(data.slug()));p.setProductType(text(data.productType(),20));p.setBrandName(text(data.brandName(),100));
        p.setDescription(data.description());p.setStatus("INACTIVE");p.setCreatedAt(now());p.setUpdatedAt(now());
        products.saveAndFlush(p);return new Result(p.getId());}
    @Transactional public Result updateProduct(long id,ProductInput data){needed(data);Product p=product(id);
        if(data.categoryId()!=null){category(data.categoryId());p.setCategoryId(data.categoryId());}
        if(data.name()!=null)p.setName(text(data.name(),200));if(data.slug()!=null)p.setSlug(slug(data.slug()));
        if(data.productType()!=null)p.setProductType(text(data.productType(),20));
        if(data.brandName()!=null)p.setBrandName(text(data.brandName(),100));
        if(data.description()!=null)p.setDescription(data.description());
        if(data.status()!=null)p.setStatus(status(data.status()));p.setUpdatedAt(now());
        products.saveAndFlush(p);return new Result(id);}
    private void variantFields(ProductVariant v,VariantInput d,boolean creating){
        if(d.skuCode()!=null)v.setSkuCode(text(d.skuCode(),80));else if(creating)throw bad();
        if(d.variantName()!=null)v.setVariantName(text(d.variantName(),200));else if(creating)throw bad();
        if(d.variantSignature()!=null)v.setVariantSignature(text(d.variantSignature(),255));else if(creating)throw bad();
        if(d.price()!=null){if(d.price().signum()<0)throw bad();v.setPrice(d.price());}else if(creating)throw bad();
        if(d.salePrice()!=null){if(d.salePrice().signum()<0)throw bad();v.setSalePrice(d.salePrice());}
        if(d.status()!=null)v.setStatus(status(d.status()));else if(creating)v.setStatus("INACTIVE");
        if(v.getSalePrice()!=null && v.getPrice()!=null && v.getSalePrice().compareTo(v.getPrice())>0)throw bad();
        v.setUpdatedAt(now());
    }
    @Transactional public Result createVariant(long productId,VariantInput data){needed(data);product(productId);ProductVariant v=new ProductVariant();
        v.setId(ids.next(Table.VARIANT));v.setProductId(productId);v.setCreatedAt(now());variantFields(v,data,true);
        variants.saveAndFlush(v);return new Result(v.getId());}
    @Transactional public Result updateVariant(long id,VariantInput data){needed(data);ProductVariant v=variant(id);variantFields(v,data,false);
        variants.saveAndFlush(v);return new Result(id);}
    @Transactional public Result replaceAttributes(long id,List<AttributeInput> inputs){variant(id);needed(inputs);
        if(inputs.size()>30)throw bad();Set<String> seen=new HashSet<>();List<VariantAttribute> values=new ArrayList<>();
        for(AttributeInput i:inputs){needed(i);String code=text(i.code(),50);if(!code.matches("[A-Z0-9_]{1,50}")||!seen.add(code))throw bad();
            values.add(VariantAttribute.create(id,code,text(i.value(),150)));}
        attributes.deleteByVariantId(id);attributes.flush();attributes.saveAllAndFlush(values);return new Result(id);}
    private void imageFields(ProductImage image,ImageInput data,boolean creating){
        if(data.variantId()!=null){ProductVariant v=variant(data.variantId());if(!v.getProductId().equals(image.getProductId()))throw bad();image.setVariantId(data.variantId());}
        if(data.imageUrl()!=null){String raw=text(data.imageUrl(),1000);
            try{URI uri=URI.create(raw);if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getFragment()!=null)throw bad();}
            catch(IllegalArgumentException ex){throw bad();}image.setImageUrl(raw);
        }else if(creating)throw bad();
        if(data.altText()!=null)image.setAltText(text(data.altText(),255));
        if(data.sortOrder()!=null){if(data.sortOrder()<0 || data.sortOrder()>100000)throw bad();image.setSortOrder(data.sortOrder());}
        else if(creating)image.setSortOrder(0);
        if(data.isPrimary()!=null)image.setIsPrimary(data.isPrimary());else if(creating)image.setIsPrimary(false);
    }
    @Transactional public Result addImage(long productId,ImageInput data){needed(data);product(productId);ProductImage i=new ProductImage();
        i.setId(ids.next(Table.IMAGE));i.setProductId(productId);i.setCreatedAt(now());imageFields(i,data,true);images.saveAndFlush(i);return new Result(i.getId());}
    @Transactional public Result addVariantImage(long variantId,ImageInput data){ProductVariant v=variant(variantId);needed(data);
        if(data.variantId()!=null&&!data.variantId().equals(variantId))throw bad();
        ImageInput scoped=new ImageInput(variantId,data.imageUrl(),data.altText(),data.sortOrder(),data.isPrimary());
        return addImage(v.getProductId(),scoped);}
    @Transactional(readOnly=true) public ImagePage listImages(int page,int size){
        if(page<0||page>100000||size<1||size>100)throw bad();
        var result=images.findAll(org.springframework.data.domain.PageRequest.of(page,size,
                org.springframework.data.domain.Sort.by("productId","sortOrder","id")));
        return new ImagePage(result.getContent().stream().map(i->new ImageData(i.getId(),i.getProductId(),i.getVariantId(),
                i.getVariantIdRef()==null?null:i.getVariantIdRef().getSkuCode(),i.getImageUrl(),i.getAltText(),i.getSortOrder(),
                Boolean.TRUE.equals(i.getIsPrimary()))).toList(),result.getNumber(),result.getSize(),result.getTotalElements(),result.getTotalPages());
    }
    @Transactional public Result updateImage(long id,ImageInput data){needed(data);ProductImage i=image(id);imageFields(i,data,false);images.saveAndFlush(i);return new Result(id);}
    @Transactional public void deleteImage(long id){ProductImage i=image(id);images.delete(i);images.flush();}
}
