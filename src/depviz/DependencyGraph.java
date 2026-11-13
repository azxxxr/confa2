package depviz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DependencyGraph {
    private final String root;
    private final DependencySource source;
    private final Map<String, List<String>> edges = new LinkedHashMap<>();
    private final Map<String, Integer> depths = new HashMap<>();

    private DependencyGraph(String root, DependencySource source) {
        this.root = root;
        this.source = source;
    }

    public static DependencyGraph build(String root, DependencySource source) throws DependencyException {
        source.directDependencies(root);
        DependencyGraph graph = new DependencyGraph(root, source);
        graph.depths.put(root, 0);
        graph.visitLevel(List.of(root), 0);
        return graph;
    }

    private void visitLevel(List<String> level, int depth) {
        if (level.isEmpty()) {
            return;
        }
        List<String> next = new ArrayList<>();
        for (String name : level) {
            List<String> dependencies = source.dependencies(name);
            edges.put(name, dependencies);
            for (String dependency : dependencies) {
                if (depths.putIfAbsent(dependency, depth + 1) == null) {
                    next.add(dependency);
                }
            }
        }
        visitLevel(next, depth + 1);
    }

    public String root() {
        return root;
    }

    public List<String> nodes() {
        return List.copyOf(edges.keySet());
    }

    public List<String> dependenciesOf(String name) {
        return edges.getOrDefault(name, List.of());
    }

    public int depthOf(String name) {
        return depths.get(name);
    }

    public int edgeCount() {
        return edges.values().stream().mapToInt(List::size).sum();
    }

    public List<List<String>> cycles() {
        List<List<String>> cycles = new ArrayList<>();
        findCycles(root, new ArrayList<>(), new HashSet<>(), cycles);
        return cycles;
    }

    public Set<List<String>> cycleEdges() {
        Set<List<String>> result = new HashSet<>();
        for (List<String> cycle : cycles()) {
            result.add(List.of(cycle.get(cycle.size() - 2), cycle.get(cycle.size() - 1)));
        }
        return result;
    }

    private void findCycles(String name, List<String> path, Set<String> finished, List<List<String>> cycles) {
        path.add(name);
        for (String dependency : dependenciesOf(name)) {
            int start = path.indexOf(dependency);
            if (start >= 0) {
                List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
                cycle.add(dependency);
                cycles.add(cycle);
            } else if (!finished.contains(dependency)) {
                findCycles(dependency, path, finished, cycles);
            }
        }
        path.remove(path.size() - 1);
        finished.add(name);
    }
}
