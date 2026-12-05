package cyberphone.com.catalog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ProductImage.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ProductImage")
public class ProductImage {
    public ProductImage() {}

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "product_id", nullable = false, columnDefinition = "BIGINT")
    private Long productId;

    @Column(name = "variant_id", nullable = true, columnDefinition = "BIGINT")
    private Long variantId;

    @Column(name = "image_url", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String imageUrl;

    @Column(name = "alt_text", nullable = true, length = 255, columnDefinition = "NVARCHAR(255)")
    private String altText;

    @Column(name = "sort_order", nullable = false, columnDefinition = "INT")
    private Integer sortOrder = 0;

    @Column(name = "is_primary", nullable = false, columnDefinition = "BIT")
    private Boolean isPrimary = false;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Product productIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "variant_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private ProductVariant variantIdRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getAltText() { return altText; }
    public void setAltText(String altText) { this.altText = altText; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Boolean getIsPrimary() { return isPrimary; }
    public void setIsPrimary(Boolean isPrimary) { this.isPrimary = isPrimary; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Product getProductIdRef() { return productIdRef; }
    public ProductVariant getVariantIdRef() { return variantIdRef; }
}
