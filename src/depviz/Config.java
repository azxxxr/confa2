package depviz;

public record Config(
        String packageName,
        String repository,
        boolean testMode,
        String outputFile,
        boolean asciiTree) {
}
