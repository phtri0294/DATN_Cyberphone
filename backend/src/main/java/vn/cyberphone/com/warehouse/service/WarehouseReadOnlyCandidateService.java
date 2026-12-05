package cyberphone.com.warehouse.service;

import java.util.List;
import java.util.Objects;
import cyberphone.com.security.integration.AccessRequestGate;

/**
 * CODE0064 Sprint3 B09/B10: internal read-only candidate; NO REST endpoint or writer.
 * An AccessRequestGate.Principal proves JWT/session only; RBAC is deliberately
 * mandatory via a trusted, current database-backed Authorizer BEFORE any read.
 * No default-allow implementation; a future reviewed composition root must wire it.
 * Page semantics are internal 1-based, bounded, stable ID ordering by Source.
 * Role/response HTTP contract is still CANDIDATE_PENDING_SIGNOFF (CODE0063).
 */
public final class WarehouseReadOnlyCandidateService {
    @FunctionalInterface public interface Authorizer {
        void requireCurrentWarehouseReadPermission(AccessRequestGate.Principal verifiedPrincipal);
    }
    public interface Source {
        Page<SupplierRow> suppliers(int zeroBasedPage, int size);
        Page<ReceiptRow> receipts(int zeroBasedPage, int size);
        Page<DeviceRow> devices(int zeroBasedPage, int size);
        Page<InventoryRow> inventory(int zeroBasedPage, int size);
    }
    public record Page<T>(List<T> rows, int page, int size, long total) {
        public Page {
            rows = List.copyOf(Objects.requireNonNull(rows, "read rows"));
            if (page < 1 || size < 1 || size > 50 || rows.size() > size || total < 0)
                throw new IllegalStateException("invalid warehouse source page");
            if (total < rows.size()) throw new IllegalStateException("invalid source total");
        }
    }
    public record SupplierRow(long id, String code, String name, String status) {}
    public record ReceiptRow(long id, String code, long supplierId, String status) {}
    public record DeviceRow(long id, long variantId, String imei, String status) {}
    public record InventoryRow(long variantId, int onHand, int reserved, int available) {}

    private final Authorizer authorizer;
    private final Source source;
    public WarehouseReadOnlyCandidateService(Authorizer authorizer, Source source) {
        this.authorizer = Objects.requireNonNull(authorizer, "RBAC authorizer required");
        this.source = Objects.requireNonNull(source, "read-only source required");
    }
    public Page<SupplierRow> suppliers(AccessRequestGate.Principal principal, int page, int size) {
        require(principal, page, size);
        return verifiedPage(source.suppliers(page - 1, size), page, size);
    }
    public Page<ReceiptRow> receipts(AccessRequestGate.Principal principal, int page, int size) {
        require(principal, page, size);
        return verifiedPage(source.receipts(page - 1, size), page, size);
    }
    public Page<DeviceRow> devices(AccessRequestGate.Principal principal, int page, int size) {
        require(principal, page, size);
        return verifiedPage(source.devices(page - 1, size), page, size);
    }
    public Page<InventoryRow> inventory(AccessRequestGate.Principal principal, int page, int size) {
        require(principal, page, size);
        return verifiedPage(source.inventory(page - 1, size), page, size);
    }
    // CODE0066: Source is a separate adapter boundary. A wrongly labeled page can
    // silently return data from the wrong offset or bypass the requested limit.
    // Check metadata AFTER each authorized read and before returning it to callers.
    private static <T> Page<T> verifiedPage(Page<T> result, int requestedPage, int requestedSize) {
        Page<T> observed = Objects.requireNonNull(result, "warehouse source page");
        if (observed.page() != requestedPage || observed.size() != requestedSize)
            throw new IllegalStateException("warehouse source page metadata mismatch");
        return observed;
    }
    private void require(AccessRequestGate.Principal principal, int page, int size) {
        // Validate caller/limits before ever issuing DB reads; never authorize by user ID
        // supplied in an HTTP body. Permission source must check live RBAC state.
        Objects.requireNonNull(principal, "verified principal required");
        if (page < 1 || page > 10000 || size < 1 || size > 50)
            throw new IllegalArgumentException("invalid warehouse page bounds");
        authorizer.requireCurrentWarehouseReadPermission(principal);
    }
}
