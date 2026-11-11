package depviz;

import java.util.List;

final class LoadOrderTest {
    private LoadOrderTest() {
    }

    static void run() throws DependencyException {
        LoadOrder diamond = LoadOrder.of(DependencyGraphTest.graph("A", "A: B C", "B: D", "C: D", "D:"));
        Check.equal(List.of("D", "B", "C", "A"), diamond.packages(), "ромб");
        Check.equal(List.of(), diamond.skippedEdges(), "ромб без циклов");

        LoadOrder cycle = LoadOrder.of(DependencyGraphTest.graph("A", "A: B", "B: C", "C: A D", "D:"));
        Check.equal(List.of("D", "C", "B", "A"), cycle.packages(), "цикл");
        Check.equal(List.of(List.of("C", "A")), cycle.skippedEdges(), "разорванное ребро цикла");

        LoadOrder self = LoadOrder.of(DependencyGraphTest.graph("A", "A: A B", "B:"));
        Check.equal(List.of("B", "A"), self.packages(), "петля");

        LoadOrder single = LoadOrder.of(DependencyGraphTest.graph("A", "A:"));
        Check.equal(List.of("A"), single.packages(), "пакет без зависимостей");

        DependencyGraph complex = DependencyGraphTest.graph("A", "A: B C", "B: C", "C:");
        List<String> order = LoadOrder.of(complex).packages();
        for (String name : complex.nodes()) {
            for (String dependency : complex.dependenciesOf(name)) {
                Check.isTrue(order.indexOf(dependency) < order.indexOf(name), dependency + " раньше " + name);
            }
        }
    }
}
