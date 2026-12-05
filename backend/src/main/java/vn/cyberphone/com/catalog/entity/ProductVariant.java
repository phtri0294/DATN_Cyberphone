package cyberphone.com.catalog.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ProductVariant.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ProductVariant")
public class ProductVariant {
    public ProductVariant() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "product_id", nullable = false, columnDefinition = "BIGINT")
    private Long productId;

    @Column(name = "sku_code", nullable = false, length = 80, columnDefinition = "VARCHAR(80)")
    private String skuCode;

    @Column(name = "variant_name", nullable = false, length = 200, columnDefinition = "NVARCHAR(200)")
    private String variantName;

    @Column(name = "variant_signature", nullable = false, length = 255, columnDefinition = "VARCHAR(255)")
    private String variantSignature;

    @Column(name = "price", nullable = false, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal price;

    @Column(name = "sale_price", nullable = true, precision = 19, scale = 2, columnDefinition = "DECIMAL(19,2)")
    private BigDecimal salePrice;

    @Column(name = "sale_start_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime saleStartAt;

    @Column(name = "sale_end_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime saleEndAt;

    @Column(name = "status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String status;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Product productIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }

    public String getVariantName() { return variantName; }
    public void setVariantName(String variantName) { this.variantName = variantName; }

    public String getVariantSignature() { return variantSignature; }
    public void setVariantSignature(String variantSignature) { this.variantSignature = variantSignature; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }

    public LocalDateTime getSaleStartAt() { return saleStartAt; }
    public void setSaleStartAt(LocalDateTime saleStartAt) { this.saleStartAt = saleStartAt; }

    public LocalDateTime getSaleEndAt() { return saleEndAt; }
    public void setSaleEndAt(LocalDateTime saleEndAt) { this.saleEndAt = saleEndAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Product getProductIdRef() { return productIdRef; }
}
