package depviz;

import java.util.List;

final class VisualizationTest {
    private VisualizationTest() {
    }

    static void run() throws DependencyException {
        testD2();
        testSvg();
        testAsciiTree();
    }

    private static void testD2() throws DependencyException {
        String d2 = D2Writer.toD2(DependencyGraphTest.graph("A", "A: B", "B: C", "C: A"));
        Check.isTrue(d2.startsWith("direction: down"), "направление D2");
        Check.isTrue(d2.contains("\"A\" -> \"B\"\n"), "ребро D2");
        Check.isTrue(d2.contains("\"C\" -> \"A\": {style.stroke-dash"), "обратное ребро D2");
        Check.isTrue(d2.contains("\"A\": {style.fill"), "выделение корня D2");
        String sameLevel = D2Writer.toD2(DependencyGraphTest.graph("A", "A: B C", "B: C", "C:"));
        Check.isTrue(!sameLevel.contains("stroke-dash"), "ребро внутри уровня D2 без выделения");
        AptPackageIndex index = AptPackageIndex.parse("Package: a\nDepends: libdb5.3\n");
        String dotted = D2Writer.toD2(DependencyGraph.build("a", index));
        Check.isTrue(dotted.contains("\"a\" -> \"libdb5.3\""), "точка в имени не создаёт вложенный объект");
    }

    private static void testSvg() throws DependencyException {
        String svg = SvgRenderer.render(DependencyGraphTest.graph("A", "A: B C", "B: A", "C:"));
        Check.isTrue(svg.startsWith("<svg xmlns=\"http://www.w3.org/2000/svg\""), "заголовок SVG");
        Check.isTrue(svg.trim().endsWith("</svg>"), "конец SVG");
        Check.equal(3, count(svg, "<rect class=\"root\"") + count(svg, "<rect x="), "узлы SVG");
        Check.equal(3, count(svg, "<path class=\"edge"), "рёбра SVG");
        Check.equal(1, count(svg, "<path class=\"edge back\""), "ребро цикла SVG");
        String sameLevel = SvgRenderer.render(DependencyGraphTest.graph("A", "A: B C", "B: C", "C:"));
        Check.equal(0, count(sameLevel, "edge back"), "ребро внутри уровня не считается циклом");
        Check.equal(1, count(sameLevel, " Q"), "ребро внутри уровня рисуется дугой");
        Check.equal("a&lt;b&gt;&amp;&quot;", SvgRenderer.escape("a<b>&\""), "экранирование XML");
        svg.lines().forEach(line -> Check.isTrue(line.length() <= 120, "длина строки SVG"));
    }

    private static void testAsciiTree() throws DependencyException {
        Check.equal(List.of("A", "├── B", "│   └── D", "└── C", "    └── D"),
                AsciiTree.render(DependencyGraphTest.graph("A", "A: B C", "B: D", "C: D", "D:")), "ромб");
        Check.equal(List.of("A", "└── B", "    └── C", "        └── A (цикл)"),
                AsciiTree.render(DependencyGraphTest.graph("A", "A: B", "B: C", "C: A")), "цикл");
        Check.equal(List.of("A", "├── B", "│   └── D", "└── C", "    └── B (*)"),
                AsciiTree.render(DependencyGraphTest.graph("A", "A: B C", "B: D", "C: B", "D:")), "повтор");
        Check.equal(List.of("A"), AsciiTree.render(DependencyGraphTest.graph("A", "A:")), "один пакет");
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }
}
