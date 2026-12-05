package cyberphone.com.cart.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import cyberphone.com.cart.dto.CartData;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * Sprint2 approved self-cart read use case contract.
 * The nested ports/rows are internal service input, not JPA entities and not HTTP DTOs.
 * Implemented by service/impl/SelfCartReadServiceImpl.
 */
public interface SelfCartReadService {
    @FunctionalInterface public interface CustomerRoleChecker {
        boolean isCurrentCustomer(long trustedUserId);

        default boolean hasAnyAssignedRole(long trustedUserId) {
            return isCurrentCustomer(trustedUserId);
        }

        default boolean isEligibleForCheckout(long trustedUserId) {
            return hasAnyAssignedRole(trustedUserId);
        }
    }
    @FunctionalInterface public interface SnapshotSource {
        CartSnapshot readOwnCart(long trustedUserId);
    }
    public record CartRow(long userId, long variantId, int quantity,
                          String variantStatus, Long productId, String productStatus,
                          Long categoryId, BigDecimal price, BigDecimal salePrice,
                          LocalDateTime saleStartAt, LocalDateTime saleEndAt,
                          Integer onHand, Integer reserved) { }
    public record CategoryRow(long id, Long parentId, String status) { }
    public record CartSnapshot(List<CartRow> rows, List<CategoryRow> categories) {
        public CartSnapshot {
            rows=List.copyOf(Objects.requireNonNull(rows,"rows"));
            categories=List.copyOf(Objects.requireNonNull(categories,"categories"));
        }
    }
    public static final class Forbidden extends SecurityException {
        public Forbidden() { super("active role assignment required"); }
    }
    CartData getForVerifiedSelf(AccessRequestGate.Principal principal);
}
