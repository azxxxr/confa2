package depviz;

public final class AllTests {
    private AllTests() {
    }

    public static void main(String[] args) throws Exception {
        MainTest.run();
        AptPackageIndexTest.run();
        AptRepositoryLoaderTest.run();
        TestRepositoryTest.run();
        DependencyGraphTest.run();
        LoadOrderTest.run();
        if (Check.failures() > 0) {
            System.out.println("Упавших тестов: " + Check.failures());
            System.exit(1);
        }
        System.out.println("Все тесты пройдены");
    }
}
