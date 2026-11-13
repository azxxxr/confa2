package depviz;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class MainTest {
    private static final String REPO_FILE = "tests/data/test_repo.txt";
    private static final String URL = "http://archive.ubuntu.com/ubuntu";

    private MainTest() {
    }

    private static Path outputDir;

    static void prepare() throws IOException {
        outputDir = Files.createTempDirectory("depviz-test");
        outputDir.toFile().deleteOnExit();
    }

    static void run() throws IOException {
        testHelp();
        testGraphOutput();
        testBooleanFlags();
        testArgumentErrors();
        testPackageErrors();
        testRepositoryErrors();
        testOutputErrors();
        testAllErrorsReported();
    }

    private static void testHelp() {
        expectOutput("Использование", "--help");
        expectOutput("Packages.gz", "-h");
    }

    private static void testGraphOutput() throws IOException {
        String svg = outputDir.resolve("a.svg").toString();
        expectOutput("пакетов 4, связей 4", "-t", "-r", REPO_FILE, "-p", "A", "-o", svg);
        Check.isTrue(Files.readString(Path.of(svg)).startsWith("<svg"), "SVG записан");
        Check.isTrue(Files.readString(outputDir.resolve("a.d2")).contains("\"A\" -> \"B\""), "D2 записан");
        expectOutput("└── C\n    └── D", "-t", "-r", REPO_FILE, "-p", "A", "-o", svg, "-a");
        expectOutput("A (цикл)", "-t", "-r", "tests/data/cycle.txt", "-p", "A", "-o", svg, "--ascii-tree");
        expectNoOutput("├──", "-t", "-r", REPO_FILE, "-p", "A", "-o", svg);
        check(Main.EXIT_ERROR, "не описан", "-t", "-r", REPO_FILE, "-p", "Z", "-o", svg);
        check(Main.EXIT_ERROR, "Строка 2", "-t", "-r", "tests/data/invalid.txt", "-p", "A", "-o", svg);
        Check.equal(Path.of("dir/g.d2"), Main.d2FileFor(Path.of("dir/g.svg")), "имя файла D2");
    }

    private static void testBooleanFlags() {
        expectError("принимает только true или false", "-p", "curl", "-r", URL, "--ascii-tree=maybe");
        expectError("принимает только true или false", "-p", "curl", "-r", URL, "--test-mode=1");
    }

    private static void testArgumentErrors() {
        expectError("Неизвестная опция", "-p", "curl", "-r", URL, "--unknown");
        expectError("Лишний аргумент", "-p", "curl", "-r", URL, "extra");
        expectError("не указано значение", "-p");
        expectError("не указано значение", "-p", "-r", URL);
        expectError("указана несколько раз", "-p", "curl", "-p", "wget", "-r", URL);
    }

    private static void testPackageErrors() {
        expectError("Не задано имя пакета", "-r", URL);
        expectError("Не задано имя пакета", "--package=", "-r", URL);
        expectError("Недопустимое имя пакета", "-p", "Curl!", "-r", URL);
        expectError("больших латинских букв", "-p", "curl", "-r", REPO_FILE, "-t");
    }

    private static void testRepositoryErrors() {
        expectError("Не задан репозиторий", "-p", "curl");
        expectError("URL-адресом", "-p", "curl", "-r", "not a url");
        expectError("URL-адресом", "-p", "curl", "-r", "ftp://example.com");
        expectError("URL-адресом", "-p", "curl", "-r", REPO_FILE);
        expectError("не найден", "-p", "A", "-r", "tests/data/missing.txt", "-t");
        expectError("не найден", "-p", "A", "-r", "tests/data", "-t");
    }

    private static void testOutputErrors() {
        expectError("<имя>.svg", "-p", "curl", "-r", URL, "-o", "graph.png");
        expectError("<имя>.svg", "-p", "curl", "-r", URL, "-o", ".svg");
        expectError("<имя>.svg", "-p", "curl", "-r", URL, "--output=");
        expectError("Каталог для файла графа", "-p", "curl", "-r", URL, "-o", "no/such/dir/g.svg");
    }

    private static void testAllErrorsReported() {
        String[] args = {"-p", "Bad!", "-r", "bad", "-o", "bad.png", "-a=bad"};
        expectError("Недопустимое имя пакета", args);
        expectError("URL-адресом", args);
        expectError("<имя>.svg", args);
        expectError("принимает только true или false", args);
    }

    static void expectOutput(String expected, String... args) {
        check(Main.EXIT_OK, expected, args);
    }

    static void expectNoOutput(String unexpected, String... args) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        int code = Main.run(args, stream, stream);
        String text = buffer.toString(StandardCharsets.UTF_8);
        Check.isTrue(code == Main.EXIT_OK && !text.contains(unexpected), "нет '" + unexpected + "' в выводе: " + text);
    }

    static void expectError(String expected, String... args) {
        check(Main.EXIT_USAGE, expected, args);
    }

    static void check(int expectedCode, String expected, String... args) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        PrintStream other = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        boolean success = expectedCode == Main.EXIT_OK;
        int code = Main.run(args, success ? stream : other, success ? other : stream);
        String text = buffer.toString(StandardCharsets.UTF_8);
        if (code != expectedCode || !text.contains(expected)) {
            Check.fail(String.join(" ", args),
                    "код " + code + ", ожидался " + expectedCode + "; нет текста '" + expected + "'; вывод: " + text);
        }
    }
}
