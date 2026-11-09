package depviz;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TestRepository implements DependencySource {
    private static final Pattern LINE = Pattern.compile("\\s*([A-Z]+)\\s*:((?:\\s*[A-Z]+)*)\\s*");
    private static final String COMMENT_PREFIX = "#";
    private static final String WHITESPACE = "\\s+";

    private final Map<String, List<String>> packages = new LinkedHashMap<>();

    private TestRepository() {
    }

    public static TestRepository load(Path path) throws DependencyException {
        try {
            return parse(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new DependencyException(
                    "Не удалось прочитать тестовый репозиторий " + path + ": " + e.getMessage(), e);
        }
    }

    public static TestRepository parse(List<String> lines) throws DependencyException {
        TestRepository repository = new TestRepository();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (!line.isEmpty() && !line.startsWith(COMMENT_PREFIX)) {
                repository.addLine(line, i + 1);
            }
        }
        return repository;
    }

    @Override
    public List<String> directDependencies(String name) throws DependencyException {
        if (!packages.containsKey(name)) {
            throw new DependencyException("Пакет '" + name + "' не описан в тестовом репозитории");
        }
        return packages.get(name);
    }

    @Override
    public List<String> dependencies(String name) {
        return packages.getOrDefault(name, List.of());
    }

    private void addLine(String line, int number) throws DependencyException {
        Matcher matcher = LINE.matcher(line);
        if (!matcher.matches()) {
            throw new DependencyException("Строка " + number + " тестового репозитория должна иметь вид "
                    + "'A: B C', где пакеты названы большими латинскими буквами: '" + line + "'");
        }
        String name = matcher.group(1);
        if (packages.containsKey(name)) {
            throw new DependencyException("Строка " + number + ": пакет " + name + " описан повторно");
        }
        String list = matcher.group(2).strip();
        List<String> dependencies = new ArrayList<>();
        if (!list.isEmpty()) {
            Arrays.stream(list.split(WHITESPACE)).filter(d -> !dependencies.contains(d)).forEach(dependencies::add);
        }
        packages.put(name, List.copyOf(dependencies));
    }
}
