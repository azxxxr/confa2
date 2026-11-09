package depviz;

import java.nio.file.Path;
import java.util.List;

final class TestRepositoryTest {
    private TestRepositoryTest() {
    }

    static void run() throws DependencyException {
        TestRepository repository = TestRepository.parse(List.of("# comment", "", "A: B C", " B :D", "C:", "D: E E"));
        Check.equal(List.of("B", "C"), repository.directDependencies("A"), "зависимости A");
        Check.equal(List.of("D"), repository.directDependencies("B"), "пробелы вокруг двоеточия");
        Check.equal(List.of(), repository.directDependencies("C"), "нет зависимостей");
        Check.equal(List.of("E"), repository.directDependencies("D"), "повторы удаляются");
        Check.equal(List.of(), repository.dependencies("E"), "неописанный пакет — лист");
        expectError(List.of("A: b"), "Строка 1");
        expectError(List.of("A B"), "Строка 1");
        expectError(List.of("A: B", "A: C"), "описан повторно");
        expectMissing(repository, "Z");
        Check.equal(List.of("B", "C"), TestRepository.load(Path.of("tests/data/test_repo.txt"))
                .directDependencies("A"), "загрузка из файла");
    }

    private static void expectError(List<String> lines, String expected) {
        try {
            TestRepository.parse(lines);
            Check.fail("ошибка разбора " + lines, "исключение не выброшено");
        } catch (DependencyException e) {
            Check.isTrue(e.getMessage().contains(expected), "сообщение: " + e.getMessage());
        }
    }

    private static void expectMissing(TestRepository repository, String name) {
        try {
            repository.directDependencies(name);
            Check.fail("пакет " + name, "исключение не выброшено");
        } catch (DependencyException e) {
            Check.isTrue(e.getMessage().contains("не описан"), "сообщение: " + e.getMessage());
        }
    }
}
