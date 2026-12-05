package cyberphone.com.warehouse.service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** CODE0043: source-only diagnostic of POTENTIAL cross-workflow lock-order cycles.
 * Resource-family graph is intentionally conservative (ignores exact row predicates,
 * isolation, indexes and SQL Server lock upgrades). It cannot prove deadlock-freedom.
 * LockMode.NONE is not modeled as a held database lock.
 */
public final class CrossWorkflowLockCyclePolicy {
    private CrossWorkflowLockCyclePolicy() { }
    public enum Resource {
        APP_USER, ORDER_ITEM, INVENTORY_BALANCE, DEVICE_UNIT,
        PRODUCT_VARIANT, PRODUCT, DISCOUNT
    }
    public enum Mode { NONE, PESSIMISTIC_READ, PESSIMISTIC_WRITE }

    public record Step(Resource resource, Mode mode) {
        public Step {
            Objects.requireNonNull(resource, "lock resource family");
            Objects.requireNonNull(mode, "lock mode");
        }
    }
    public record Workflow(String name, List<Step> steps) {
        public Workflow {
            if (name == null || name.isBlank())
                throw new IllegalArgumentException("missing workflow name");
            steps = List.copyOf(Objects.requireNonNull(steps, "lock steps"));
            if (steps.isEmpty() || steps.size() > 16)
                throw new IllegalArgumentException("invalid workflow steps");
            Set<Resource> acquired = EnumSet.noneOf(Resource.class);
            for (Step step : steps) {
                Objects.requireNonNull(step, "null lock step");
                if (step.mode() != Mode.NONE && !acquired.add(step.resource()))
                    throw new IllegalArgumentException("same resource family locked twice in workflow");
            }
        }
    }
    public record Assessment(boolean potentialCycle, List<Resource> exampleCycle,
                             boolean approvedForWarehouseWrite) {
        public Assessment {
            exampleCycle = List.copyOf(exampleCycle);
            if (approvedForWarehouseWrite)
                throw new IllegalArgumentException("G3 write is not approved by lock assessment");
            if (potentialCycle != !exampleCycle.isEmpty())
                throw new IllegalArgumentException("inconsistent cycle result");
        }
    }

    public static Assessment assess(List<Workflow> workflows) {
        Objects.requireNonNull(workflows, "workflows");
        if (workflows.isEmpty() || workflows.size() > 32)
            throw new IllegalArgumentException("invalid workflow count");
        Set<String> workflowNames = new HashSet<>();
        Map<Resource, Set<Resource>> edges = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) edges.put(resource, EnumSet.noneOf(Resource.class));
        for (Workflow flow : workflows) {
            if (flow == null || !workflowNames.add(flow.name()))
                throw new IllegalArgumentException("null or duplicate workflow");
            List<Resource> locked = new ArrayList<>();
            for (Step step : flow.steps()) {
                if (step.mode() != Mode.NONE) locked.add(step.resource());
            }
            // Every earlier acquisition precedes each later acquisition, not just neighbors.
            for (int i = 0; i < locked.size(); ++i)
                for (int j = i + 1; j < locked.size(); ++j)
                    edges.get(locked.get(i)).add(locked.get(j));
        }
        Set<Resource> completed = EnumSet.noneOf(Resource.class);
        Set<Resource> active = EnumSet.noneOf(Resource.class);
        List<Resource> path = new ArrayList<>();
        for (Resource resource : Resource.values()) {
            List<Resource> cycle = visit(resource, edges, completed, active, path);
            if (!cycle.isEmpty()) return new Assessment(true, cycle, false);
        }
        return new Assessment(false, List.of(), false);
    }

    private static List<Resource> visit(Resource node, Map<Resource, Set<Resource>> edges,
            Set<Resource> completed, Set<Resource> active, List<Resource> path) {
        if (completed.contains(node)) return List.of();
        if (active.contains(node)) {
            int start = path.indexOf(node);
            List<Resource> cycle = new ArrayList<>(path.subList(start, path.size()));
            cycle.add(node);
            return cycle;
        }
        active.add(node);
        path.add(node);
        for (Resource neighbor : Resource.values()) {
            if (edges.get(node).contains(neighbor)) {
                List<Resource> cycle = visit(neighbor, edges, completed, active, path);
                if (!cycle.isEmpty()) return cycle;
            }
        }
        path.remove(path.size() - 1);
        active.remove(node);
        completed.add(node);
        return List.of();
    }
}
