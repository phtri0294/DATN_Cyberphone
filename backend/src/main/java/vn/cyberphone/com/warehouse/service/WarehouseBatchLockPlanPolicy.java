package cyberphone.com.warehouse.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** CODE0043: deterministic lock-acquisition PLAN for a future multi-line Warehouse operation.
 * A plan is advisory; it does NOT acquire locks, grant G3 authority, persist, or expose HTTP.
 * Required phases (NOT per-row interleaving): all OrderItem IDs ascending; all distinct
 * InventoryBalance.variantId ascending; all distinct DeviceUnit IDs ascending.
 * The plan cannot assert deadlock freedom across Checkout/catalog-editor flows.
 */
public final class WarehouseBatchLockPlanPolicy {
    private WarehouseBatchLockPlanPolicy() { }

    public record Line(long orderItemId, long variantId, Long deviceUnitId) {
        public Line {
            if (orderItemId <= 0 || variantId <= 0 || (deviceUnitId != null && deviceUnitId <= 0))
                throw new IllegalArgumentException("invalid Warehouse line identifier");
        }
    }

    public record Plan(List<Long> orderItemIds, List<Long> variantIds,
                       List<Long> deviceUnitIds, boolean approvedForWrite) {
        public Plan {
            orderItemIds = List.copyOf(orderItemIds);
            variantIds = List.copyOf(variantIds);
            deviceUnitIds = List.copyOf(deviceUnitIds);
            if (approvedForWrite) throw new IllegalArgumentException("G3 Warehouse write is not approved");
            requireAscendingUnique(orderItemIds);
            requireAscendingUnique(variantIds);
            requireAscendingUnique(deviceUnitIds);
        }
    }

    public static Plan reviewPlan(List<Line> lines) {
        Objects.requireNonNull(lines, "Warehouse lines");
        if (lines.isEmpty() || lines.size() > 200)
            throw new IllegalArgumentException("Warehouse batch size must be between 1 and 200");
        Set<Long> uniqueItems = new HashSet<>();
        Set<Long> uniqueDevices = new HashSet<>();
        List<Long> itemIds = new ArrayList<>();
        Set<Long> variantIds = new HashSet<>();
        List<Long> deviceIds = new ArrayList<>();
        for (Line line : lines) {
            if (line == null) throw new IllegalArgumentException("null Warehouse line");
            if (!uniqueItems.add(line.orderItemId()))
                throw new IllegalArgumentException("duplicate OrderItem in batch");
            if (line.deviceUnitId() != null && !uniqueDevices.add(line.deviceUnitId()))
                throw new IllegalArgumentException("DeviceUnit used by multiple lines");
            itemIds.add(line.orderItemId());
            variantIds.add(line.variantId());
            if (line.deviceUnitId() != null) deviceIds.add(line.deviceUnitId());
        }
        itemIds.sort(Comparator.naturalOrder());
        deviceIds.sort(Comparator.naturalOrder());
        List<Long> sortedVariants = new ArrayList<>(variantIds);
        sortedVariants.sort(Comparator.naturalOrder());
        // NO permission to write. The future writer must also pass approved state/payment/
        // ownership checks and enforce one outer transaction and global lock ordering.
        return new Plan(itemIds, sortedVariants, deviceIds, false);
    }

    private static void requireAscendingUnique(List<Long> ids) {
        long previous = 0;
        for (Long id : ids) {
            if (id == null || id <= previous)
                throw new IllegalArgumentException("non-positive, unsorted or duplicate lock key");
            previous = id;
        }
    }
}
