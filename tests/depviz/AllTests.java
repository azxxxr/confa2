package depviz;

public final class AllTests {
    private AllTests() {
    }

    public static void main(String[] args) throws Exception {
        MainTest.prepare();
        MainTest.run();
        AptPackageIndexTest.run();
        AptRepositoryLoaderTest.run();
        TestRepositoryTest.run();
        DependencyGraphTest.run();
        LoadOrderTest.run();
        VisualizationTest.run();
        if (Check.failures() > 0) {
            System.out.println("Упавших тестов: " + Check.failures());
            System.exit(1);
        }
        System.out.println("Все тесты пройдены");
    }
}
