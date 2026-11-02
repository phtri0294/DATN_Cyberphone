package vn.cyberphone.controller;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import vn.cyberphone.dto.CatalogDtos.*;
import vn.cyberphone.service.CatalogService;
import vn.cyberphone.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Task: S2-05 / S2-06 | Dũng
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return service.getCategories();
    }

    @GetMapping("/products")
    public Page<ProductSummaryResponse> products(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Trang hoặc kích thước trang không hợp lệ"
            );
        }

        return service.searchProducts(
                new ProductSearchCriteria(q, categoryId, minPrice, maxPrice),
                sort,
                PageRequest.of(page, size)
        );
    }

    @GetMapping("/products/{id}")
    public ProductDetailResponse detail(@PathVariable Long id) {
        return service.getProductDetail(id);
    }
}