package cyberphone.com.favorite.entity.id;

import java.io.Serializable;
import java.util.Objects;

public class ProductFavoriteId implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long userId;
    private Long productId;

    public ProductFavoriteId() {}

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ProductFavoriteId other)) return false;
        return Objects.equals(userId, other.userId) && Objects.equals(productId, other.productId);
    }
    @Override public int hashCode() { return Objects.hash(userId, productId); }
}
