package depviz;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

public final class Main {
    public static final int EXIT_OK = 0;
    public static final int EXIT_ERROR = 1;
    public static final int EXIT_USAGE = 2;

    private static final String SVG_EXTENSION = ".svg";
    private static final String D2_EXTENSION = ".d2";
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
        Path svgFile = Path.of(config.outputFile());
        Path d2File = d2FileFor(svgFile);
        write(d2File, D2Writer.toD2(graph));
        write(svgFile, SvgRenderer.render(graph));
        out.println("Граф пакета " + graph.root() + ": пакетов " + graph.nodes().size()
                + ", связей " + graph.edgeCount());
        out.println("Описание на языке D2: " + d2File);
        out.println("Изображение SVG: " + svgFile);
        if (config.asciiTree()) {
            AsciiTree.render(graph).forEach(out::println);
        }
    }

    static Path d2FileFor(Path svgFile) {
        String name = svgFile.getFileName().toString();
        return svgFile.resolveSibling(name.substring(0, name.length() - SVG_EXTENSION.length()) + D2_EXTENSION);
    }

    private static void write(Path file, String content) throws DependencyException {
        try {
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DependencyException("Не удалось записать файл " + file + ": " + e.getMessage(), e);
        }
    }

    static DependencySource openSource(Config config) throws DependencyException {
        if (config.testMode()) {
            return TestRepository.load(Path.of(config.repository()));
        }
        return AptRepositoryLoader.load(config.repository());
    }

    private static void printHelp(PrintStream out) {
        out.println(USAGE);
        out.println("Опции:");
        Arrays.stream(Option.values()).map(Option::helpLine).forEach(out::println);
        out.println("Значение можно указать через пробел или через '=': -p curl, --package=curl.");
        out.println("Флагам можно явно задать значение: --test-mode=true, --ascii-tree=false.");
        out.println("Файл графа по умолчанию: " + ConfigValidator.DEFAULT_OUTPUT
                + ", рядом сохраняется описание на языке D2 (.d2)");
        out.println("Обозначения в ASCII-дереве: (*) — зависимости показаны выше, (цикл) — циклическая зависимость");
        out.println("Если URL не указывает на файл Packages, берётся " + AptRepositoryLoader.DEFAULT_INDEX_PATH);
    }
}
