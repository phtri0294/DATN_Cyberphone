package cyberphone.com.favorite.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.catalog.entity.Product;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import cyberphone.com.favorite.entity.id.ProductFavoriteId;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ProductFavorite.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ProductFavorite")
@IdClass(ProductFavoriteId.class)
public class ProductFavorite {
    protected ProductFavorite() {}

    public static ProductFavorite create(long userId, long productId, LocalDateTime createdAt) {
        ProductFavorite favorite = new ProductFavorite();
        favorite.userId = userId; favorite.productId = productId; favorite.createdAt = createdAt;
        return favorite;
    }

    @Id
    @Column(name = "user_id", nullable = false, columnDefinition = "BIGINT")
    private Long userId;

    @Id
    @Column(name = "product_id", nullable = false, columnDefinition = "BIGINT")
    private Long productId;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser userIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Product productIdRef;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public AppUser getUserIdRef() { return userIdRef; }
    public Product getProductIdRef() { return productIdRef; }
}
