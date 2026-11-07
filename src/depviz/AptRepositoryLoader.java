package depviz;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.zip.GZIPInputStream;

public final class AptRepositoryLoader {
    public static final String DEFAULT_INDEX_PATH = "dists/noble/main/binary-amd64/Packages.gz";

    private static final Duration TIMEOUT = Duration.ofSeconds(60);
    private static final int GZIP_HEADER_LENGTH = 2;
    private static final int BYTE_MASK = 0xff;
    private static final int BITS_IN_BYTE = 8;

    private AptRepositoryLoader() {
    }

    public static AptPackageIndex load(String repository) throws DependencyException {
        URI uri = resolveIndexUri(repository);
        return AptPackageIndex.parse(decode(download(uri), uri));
    }

    static URI resolveIndexUri(String repository) {
        String base = repository.endsWith("/") ? repository.substring(0, repository.length() - 1) : repository;
        if (base.endsWith("/Packages") || base.endsWith("/Packages.gz")) {
            return URI.create(base);
        }
        return URI.create(base + "/" + DEFAULT_INDEX_PATH);
    }

    static String decode(byte[] data, URI source) throws DependencyException {
        if (!isGzip(data)) {
            return new String(data, StandardCharsets.UTF_8);
        }
        try (InputStream input = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DependencyException("Не удалось распаковать индекс пакетов " + source, e);
        }
    }

    private static boolean isGzip(byte[] data) {
        if (data.length < GZIP_HEADER_LENGTH) {
            return false;
        }
        int magic = (data[0] & BYTE_MASK) | ((data[1] & BYTE_MASK) << BITS_IN_BYTE);
        return magic == GZIPInputStream.GZIP_MAGIC;
    }

    private static byte[] download(URI uri) throws DependencyException {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(TIMEOUT)
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                throw new DependencyException("Сервер вернул код " + response.statusCode() + " для " + uri);
            }
            return response.body();
        } catch (IOException e) {
            throw new DependencyException("Не удалось загрузить индекс пакетов " + uri + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DependencyException("Загрузка индекса пакетов прервана", e);
        }
    }
}
