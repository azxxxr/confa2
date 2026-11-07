package depviz;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

final class AptRepositoryLoaderTest {
    private static final String BASE = "http://archive.ubuntu.com/ubuntu";
    private static final URI SOURCE = URI.create(BASE);

    private AptRepositoryLoaderTest() {
    }

    static void run() throws DependencyException, IOException {
        Check.equal(URI.create(BASE + "/" + AptRepositoryLoader.DEFAULT_INDEX_PATH),
                AptRepositoryLoader.resolveIndexUri(BASE), "URL по умолчанию");
        Check.equal(URI.create(BASE + "/" + AptRepositoryLoader.DEFAULT_INDEX_PATH),
                AptRepositoryLoader.resolveIndexUri(BASE + "/"), "URL со слешем");
        String direct = BASE + "/dists/jammy/universe/binary-arm64/Packages";
        Check.equal(URI.create(direct), AptRepositoryLoader.resolveIndexUri(direct), "прямая ссылка на Packages");
        String text = "Package: a\nDepends: b\n";
        Check.equal(text, AptRepositoryLoader.decode(text.getBytes(StandardCharsets.UTF_8), SOURCE), "текст");
        Check.equal(text, AptRepositoryLoader.decode(gzip(text), SOURCE), "gzip");
    }

    private static byte[] gzip(String text) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (GZIPOutputStream output = new GZIPOutputStream(buffer)) {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
        return buffer.toByteArray();
    }
}
