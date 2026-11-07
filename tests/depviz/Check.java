package depviz;

import java.util.Objects;

final class Check {
    private static int failures;

    private Check() {
    }

    static void equal(Object expected, Object actual, String name) {
        if (!Objects.equals(expected, actual)) {
            fail(name, "ожидалось " + expected + ", получено " + actual);
        }
    }

    static void isTrue(boolean condition, String name) {
        if (!condition) {
            fail(name, "условие не выполнено");
        }
    }

    static void fail(String name, String details) {
        failures++;
        System.out.println("ТЕСТ УПАЛ: " + name);
        System.out.println("  " + details);
    }

    static int failures() {
        return failures;
    }
}
