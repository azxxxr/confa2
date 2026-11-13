package depviz;

import java.util.List;
import java.util.Set;

public final class D2Writer {
    private static final String ROOT_STYLE = "{style.fill: \"#ffe8b0\"; style.bold: true}";
    private static final String BACK_EDGE_STYLE = "{style.stroke-dash: 4; style.stroke: \"#c0392b\"}";

    private D2Writer() {
    }

    public static String toD2(DependencyGraph graph) {
        StringBuilder text = new StringBuilder("direction: down\n\n");
        text.append(quote(graph.root())).append(": ").append(ROOT_STYLE).append('\n');
        for (String name : graph.nodes()) {
            text.append(quote(name)).append('\n');
        }
        text.append('\n');
        Set<List<String>> cycleEdges = graph.cycleEdges();
        for (String name : graph.nodes()) {
            for (String dependency : graph.dependenciesOf(name)) {
                text.append(quote(name)).append(" -> ").append(quote(dependency));
                if (cycleEdges.contains(List.of(name, dependency))) {
                    text.append(": ").append(BACK_EDGE_STYLE);
                }
                text.append('\n');
            }
        }
        return text.toString();
    }

    private static String quote(String name) {
        return "\"" + name.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
