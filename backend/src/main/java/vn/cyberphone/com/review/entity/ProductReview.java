package cyberphone.com.review.entity;


import cyberphone.com.account.entity.AppUser;
import cyberphone.com.order.entity.OrderItem;
import cyberphone.com.catalog.entity.Product;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Task: S2-DB-01-PR-A | Writer (plan): Sang | Reviewer (plan): Trí
 * Generated as unapproved V3.6 JPA mapping candidate, not a reviewed PR.
 * Source: Data Dictionary V3.6, table ProductReview.
 * ID generation, DB indexes and cross-field constraints remain separate decisions.
 */
@Entity
@Table(name = "ProductReview")
public class ProductReview {
    protected ProductReview() {}

    public static ProductReview create(long id, long userId, long productId, long orderItemId,
            int rating, String comment, LocalDateTime now) {
        ProductReview review = new ProductReview();
        review.id = id; review.userId = userId; review.productId = productId;
        review.orderItemId = orderItemId; review.rating = rating; review.comment = comment;
        review.status = "PENDING"; review.createdAt = now; review.updatedAt = now;
        return review;
    }

    @Id
    @Column(name = "id", nullable = false, columnDefinition = "BIGINT")
    private Long id;

    @Column(name = "user_id", nullable = false, columnDefinition = "BIGINT")
    private Long userId;

    @Column(name = "product_id", nullable = false, columnDefinition = "BIGINT")
    private Long productId;

    @Column(name = "order_item_id", nullable = false, columnDefinition = "BIGINT")
    private Long orderItemId;

    @Column(name = "rating", nullable = false, columnDefinition = "INT")
    private Integer rating;

    @Column(name = "comment", nullable = true, length = 2000, columnDefinition = "NVARCHAR(2000)")
    private String comment;

    @Column(name = "status", nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private String status;

    @Column(name = "moderated_by", nullable = true, columnDefinition = "BIGINT")
    private Long moderatedBy;

    @Column(name = "moderated_at", nullable = true, columnDefinition = "DATETIME2(3)")
    private LocalDateTime moderatedAt;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME2(3)")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private AppUser userIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private Product productIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", referencedColumnName = "id", insertable = false, updatable = false, nullable = false)
    private OrderItem orderItemIdRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "moderated_by", referencedColumnName = "id", insertable = false, updatable = false, nullable = true)
    private AppUser moderatedByRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(Long moderatedBy) { this.moderatedBy = moderatedBy; }

    public LocalDateTime getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(LocalDateTime moderatedAt) { this.moderatedAt = moderatedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public AppUser getUserIdRef() { return userIdRef; }
    public Product getProductIdRef() { return productIdRef; }
    public OrderItem getOrderItemIdRef() { return orderItemIdRef; }
    public AppUser getModeratedByRef() { return moderatedByRef; }
}
