package depviz;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class Main {
    public static final int EXIT_OK = 0;
    public static final int EXIT_ERROR = 1;
    public static final int EXIT_USAGE = 2;

    private static final String USAGE = "Использование: depviz -p <пакет> -r <репозиторий> [-t] [-o <файл.svg>] [-a]";

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            Map<Option, String> values = ArgumentParser.parse(args);
            if (values.containsKey(Option.HELP)) {
                printHelp(out);
            } else {
                execute(ConfigValidator.validate(values), out);
            }
            return EXIT_OK;
        } catch (ConfigException e) {
            e.errors().forEach(error -> err.println("Ошибка: " + error));
            err.println(USAGE);
            return EXIT_USAGE;
        } catch (DependencyException e) {
            err.println("Ошибка: " + e.getMessage());
            return EXIT_ERROR;
        }
    }

    private static void execute(Config config, PrintStream out) throws DependencyException {
        DependencyGraph graph = DependencyGraph.build(config.packageName(), openSource(config));
        printGraph(graph, out);
    }

    static DependencySource openSource(Config config) throws DependencyException {
        if (config.testMode()) {
            return TestRepository.load(Path.of(config.repository()));
        }
        return AptRepositoryLoader.load(config.repository());
    }

    private static void printGraph(DependencyGraph graph, PrintStream out) {
        out.println("Граф зависимостей пакета " + graph.root() + ":");
        for (String name : graph.nodes()) {
            List<String> dependencies = graph.dependenciesOf(name);
            String targets = dependencies.isEmpty() ? "(нет зависимостей)" : String.join(", ", dependencies);
            out.println("  " + name + " -> " + targets);
        }
        out.println("Пакетов: " + graph.nodes().size() + ", связей: " + graph.edgeCount());
        List<List<String>> cycles = graph.cycles();
        if (cycles.isEmpty()) {
            out.println("Циклических зависимостей нет");
        }
        cycles.forEach(cycle -> out.println("Циклическая зависимость: " + String.join(" -> ", cycle)));
    }

    private static void printHelp(PrintStream out) {
        out.println(USAGE);
        out.println("Опции:");
        Arrays.stream(Option.values()).map(Option::helpLine).forEach(out::println);
        out.println("Значение можно указать через пробел или через '=': -p curl, --package=curl.");
        out.println("Флагам можно явно задать значение: --test-mode=true, --ascii-tree=false.");
        out.println("Файл графа по умолчанию: " + ConfigValidator.DEFAULT_OUTPUT);
        out.println("Если URL не указывает на файл Packages, берётся " + AptRepositoryLoader.DEFAULT_INDEX_PATH);
    }
}
