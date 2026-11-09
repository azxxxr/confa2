package depviz;

import java.util.List;

final class AptPackageIndexTest {
    private static final String INDEX = String.join("\n",
            "Package: curl",
            "Version: 8.5.0-2ubuntu10",
            "Depends: libc6 (>= 2.34), libcurl4t64 (= 8.5.0-2ubuntu10), zlib1g (>= 1:1.1.4)",
            "Description: command line tool",
            " continuation line: with colon",
            " .",
            "",
            "Package: tool",
            "Pre-Depends: dpkg (>= 1.19)",
            "Depends: python3:any, debconf (>= 0.5) | debconf-2.0, libc6, dpkg",
            "",
            "Package: mawk",
            "Provides: awk",
            "",
            "Package: libc6",
            "");

    private AptPackageIndexTest() {
    }

    static void run() throws DependencyException {
        AptPackageIndex index = AptPackageIndex.parse(INDEX);
        Check.equal(List.of("libc6", "libcurl4t64", "zlib1g"), index.directDependencies("curl"), "зависимости curl");
        Check.equal(List.of("dpkg", "python3", "debconf", "libc6"), index.directDependencies("tool"),
                "Pre-Depends, альтернативы, архитектура и повторы");
        Check.equal(List.of(), index.directDependencies("libc6"), "пакет без зависимостей");
        Check.equal(List.of("mawk"), index.providersOf("awk"), "виртуальный пакет");
        Check.isTrue(index.contains("mawk") && !index.contains("awk"), "реальные и виртуальные пакеты");
        Check.equal(List.of("mawk"), index.dependencies("awk"), "виртуальный пакет ведёт к поставщику");
        Check.equal(List.of(), index.dependencies("missing"), "отсутствующий пакет — лист");
        expectError(index, "awk", "виртуальный");
        expectError(index, "missing", "не найден");
        Check.equal(List.of(), AptPackageIndex.parseDependencyField(null), "пустое поле");
        Check.isTrue(AptPackageIndex.parse("Package: a\r\nDepends: b\r\n\r\nPackage: b\r\n").contains("b"),
                "переводы строк Windows");
    }

    private static void expectError(AptPackageIndex index, String name, String expected) {
        try {
            index.directDependencies(name);
            Check.fail("ошибка для " + name, "исключение не выброшено");
        } catch (DependencyException e) {
            Check.isTrue(e.getMessage().contains(expected), "сообщение для " + name + ": " + e.getMessage());
        }
    }
}
