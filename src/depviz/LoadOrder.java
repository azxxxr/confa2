package depviz;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LoadOrder {
    private final DependencyGraph graph;
    private final Set<String> loaded = new LinkedHashSet<>();
    private final Set<String> inProgress = new HashSet<>();
    private final List<List<String>> skippedEdges = new ArrayList<>();

    private LoadOrder(DependencyGraph graph) {
        this.graph = graph;
    }

    public static LoadOrder of(DependencyGraph graph) {
        LoadOrder order = new LoadOrder(graph);
        order.load(graph.root());
        return order;
    }

    private void load(String name) {
        inProgress.add(name);
        for (String dependency : graph.dependenciesOf(name)) {
            if (inProgress.contains(dependency)) {
                skippedEdges.add(List.of(name, dependency));
            } else if (!loaded.contains(dependency)) {
                load(dependency);
            }
        }
        inProgress.remove(name);
        loaded.add(name);
    }

    public List<String> packages() {
        return List.copyOf(loaded);
    }

    public List<List<String>> skippedEdges() {
        return List.copyOf(skippedEdges);
    }
}
