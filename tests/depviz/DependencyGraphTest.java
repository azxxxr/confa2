package depviz;

import java.util.List;

final class DependencyGraphTest {
    private DependencyGraphTest() {
    }

    static DependencyGraph graph(String root, String... lines) throws DependencyException {
        return DependencyGraph.build(root, TestRepository.parse(List.of(lines)));
    }

    static void run() throws DependencyException {
        DependencyGraph diamond = graph("A", "A: B C", "B: D", "C: D", "D:");
        Check.equal(List.of("A", "B", "C", "D"), diamond.nodes(), "порядок BFS");
        Check.equal(4, diamond.edgeCount(), "число связей");
        Check.equal(2, diamond.depthOf("D"), "уровень D");
        Check.equal(List.of(), diamond.cycles(), "ромб без циклов");

        DependencyGraph cycle = graph("A", "A: B", "B: C", "C: A D", "D:");
        Check.equal(List.of("A", "B", "C", "D"), cycle.nodes(), "цикл обходится один раз");
        Check.equal(List.of(List.of("A", "B", "C", "A")), cycle.cycles(), "найден цикл");
        Check.equal(java.util.Set.of(List.of("C", "A")), cycle.cycleEdges(), "ребро, замыкающее цикл");

        DependencyGraph self = graph("A", "A: A B", "B:");
        Check.equal(List.of(List.of("A", "A")), self.cycles(), "петля");

        DependencyGraph partial = graph("B", "A: B", "B: C", "C:");
        Check.equal(List.of("B", "C"), partial.nodes(), "только достижимые пакеты");

        DependencyGraph undeclared = graph("A", "A: X");
        Check.equal(List.of("A", "X"), undeclared.nodes(), "неописанная зависимость — лист");

        StringBuilder chain = new StringBuilder();
        for (char c = 'A'; c < 'Z'; c++) {
            chain.append(c).append(": ").append((char) (c + 1)).append('\n');
        }
        DependencyGraph longChain = graph("A", chain.toString().split("\n"));
        Check.equal(26, longChain.nodes().size(), "длинная цепочка");
    }
}
