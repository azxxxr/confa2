package depviz;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AsciiTree {
    public static final String REPEAT_MARK = " (*)";
    public static final String CYCLE_MARK = " (цикл)";

    private static final String BRANCH = "├── ";
    private static final String LAST_BRANCH = "└── ";
    private static final String PIPE = "│   ";
    private static final String SPACE = "    ";

    private final DependencyGraph graph;
    private final List<String> lines = new ArrayList<>();
    private final Set<String> expanded = new HashSet<>();
    private final Set<String> path = new HashSet<>();

    private AsciiTree(DependencyGraph graph) {
        this.graph = graph;
    }

    public static List<String> render(DependencyGraph graph) {
        AsciiTree tree = new AsciiTree(graph);
        tree.lines.add(graph.root());
        tree.expand(graph.root(), "");
        return tree.lines;
    }

    private void expand(String name, String prefix) {
        expanded.add(name);
        path.add(name);
        List<String> dependencies = graph.dependenciesOf(name);
        for (int i = 0; i < dependencies.size(); i++) {
            boolean last = i == dependencies.size() - 1;
            String dependency = dependencies.get(i);
            String mark = markOf(dependency);
            lines.add(prefix + (last ? LAST_BRANCH : BRANCH) + dependency + mark);
            if (mark.isEmpty() && !expanded.contains(dependency)) {
                expand(dependency, prefix + (last ? SPACE : PIPE));
            }
        }
        path.remove(name);
    }

    private String markOf(String name) {
        if (path.contains(name)) {
            return CYCLE_MARK;
        }
        boolean hasChildren = !graph.dependenciesOf(name).isEmpty();
        return expanded.contains(name) && hasChildren ? REPEAT_MARK : "";
    }
}
