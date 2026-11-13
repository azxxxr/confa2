package depviz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class SvgRenderer {
    private static final int NODE_HEIGHT = 30;
    private static final int CHAR_WIDTH = 8;
    private static final int NODE_PADDING = 20;
    private static final int MIN_NODE_WIDTH = 40;
    private static final int H_GAP = 20;
    private static final int V_GAP = 60;
    private static final int MARGIN = 20;
    private static final int TEXT_OFFSET = 5;

    private final DependencyGraph graph;
    private final Map<String, int[]> boxes = new HashMap<>();
    private final StringBuilder svg = new StringBuilder();
    private int width;
    private int height;

    private SvgRenderer(DependencyGraph graph) {
        this.graph = graph;
    }

    public static String render(DependencyGraph graph) {
        SvgRenderer renderer = new SvgRenderer(graph);
        renderer.layout();
        renderer.writeHeader();
        renderer.writeEdges();
        renderer.writeNodes();
        renderer.svg.append("</svg>\n");
        return renderer.svg.toString();
    }

    private void layout() {
        Map<Integer, List<String>> layers = new TreeMap<>();
        for (String name : graph.nodes()) {
            layers.computeIfAbsent(graph.depthOf(name), key -> new ArrayList<>()).add(name);
        }
        int maxRow = layers.values().stream().mapToInt(this::rowWidth).max().orElse(0);
        width = maxRow + 2 * MARGIN;
        height = 2 * MARGIN + layers.size() * NODE_HEIGHT + (layers.size() - 1) * V_GAP;
        layers.forEach((depth, row) -> placeRow(row, depth, (maxRow - rowWidth(row)) / 2 + MARGIN));
    }

    private int rowWidth(List<String> row) {
        return row.stream().mapToInt(SvgRenderer::nodeWidth).sum() + (row.size() - 1) * H_GAP;
    }

    private void placeRow(List<String> row, int depth, int startX) {
        int x = startX;
        int y = MARGIN + depth * (NODE_HEIGHT + V_GAP);
        for (String name : row) {
            boxes.put(name, new int[] {x, y, nodeWidth(name)});
            x += nodeWidth(name) + H_GAP;
        }
    }

    private static int nodeWidth(String name) {
        return Math.max(MIN_NODE_WIDTH, name.length() * CHAR_WIDTH + NODE_PADDING);
    }

    private void writeHeader() {
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(width)
                .append("\" height=\"").append(height).append("\" viewBox=\"0 0 ")
                .append(width).append(' ').append(height).append("\">\n")
                .append("<defs>\n<marker id=\"arrow\" markerWidth=\"10\" markerHeight=\"8\" refX=\"10\" refY=\"4\"")
                .append(" orient=\"auto\">\n<path d=\"M0,0 L10,4 L0,8 z\" fill=\"#555\"/>\n</marker>\n</defs>\n")
                .append("<style>\nrect { fill: #e8f1fb; stroke: #2c5d8f; }\n")
                .append("rect.root { fill: #ffe8b0; stroke: #b07800; }\n")
                .append("text { font-family: monospace; font-size: 13px; text-anchor: middle; }\n")
                .append("path.edge { fill: none; stroke: #555; marker-end: url(#arrow); }\n")
                .append("path.back { stroke: #c0392b; stroke-dasharray: 5 4; }\n</style>\n")
                .append("<rect width=\"100%\" height=\"100%\" style=\"fill: #fff; stroke: none\"/>\n");
    }

    private void writeEdges() {
        Set<List<String>> cycleEdges = graph.cycleEdges();
        for (String name : graph.nodes()) {
            for (String dependency : graph.dependenciesOf(name)) {
                String path = edgePath(name, dependency);
                boolean back = cycleEdges.contains(List.of(name, dependency));
                svg.append("<path class=\"").append(back ? "edge back" : "edge")
                        .append("\" d=\"").append(path).append("\"/>\n");
            }
        }
    }

    private String edgePath(String name, String dependency) {
        int[] from = boxes.get(name);
        int[] to = boxes.get(dependency);
        int x1 = from[0] + from[2] / 2;
        int x2 = to[0] + to[2] / 2;
        int fromDepth = graph.depthOf(name);
        int toDepth = graph.depthOf(dependency);
        if (toDepth > fromDepth) {
            return "M" + x1 + "," + (from[1] + NODE_HEIGHT) + " L" + x2 + "," + to[1];
        }
        int bottom = from[1] + NODE_HEIGHT;
        if (toDepth == fromDepth) {
            return "M" + x1 + "," + bottom + " Q" + (x1 + x2) / 2 + "," + (bottom + V_GAP / 2)
                    + " " + x2 + "," + bottom;
        }
        return "M" + x1 + "," + from[1] + " L" + x2 + "," + (to[1] + NODE_HEIGHT);
    }

    private void writeNodes() {
        for (String name : graph.nodes()) {
            int[] box = boxes.get(name);
            svg.append("<rect").append(name.equals(graph.root()) ? " class=\"root\"" : "")
                    .append(" x=\"").append(box[0]).append("\" y=\"").append(box[1])
                    .append("\" width=\"").append(box[2]).append("\" height=\"").append(NODE_HEIGHT)
                    .append("\" rx=\"5\"/>\n<text x=\"").append(box[0] + box[2] / 2)
                    .append("\" y=\"").append(box[1] + NODE_HEIGHT / 2 + TEXT_OFFSET).append("\">")
                    .append(escape(name)).append("</text>\n");
        }
    }

    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
