package depviz;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

final class MainTest {
    private static final String REPO_FILE = "tests/data/test_repo.txt";
    private static final String URL = "http://archive.ubuntu.com/ubuntu";

    private MainTest() {
    }

    static void run() {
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

    private static void testGraphOutput() {
        expectOutput("A -> B, C", "-t", "-r", REPO_FILE, "-p", "A");
        expectOutput("Пакетов: 4, связей: 4", "-t", "-r", REPO_FILE, "-p", "A");
        expectOutput("Циклических зависимостей нет", "-t", "-r", REPO_FILE, "-p", "A");
        expectOutput("Циклическая зависимость: A -> B -> C -> A", "-t", "-r", "tests/data/cycle.txt", "-p", "A");
        expectOutput("D -> (нет зависимостей)", "-t", "-r", REPO_FILE, "-p", "D");
        check(Main.EXIT_ERROR, "не описан", "-t", "-r", REPO_FILE, "-p", "Z");
        check(Main.EXIT_ERROR, "Строка 2", "-t", "-r", "tests/data/invalid.txt", "-p", "A");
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
