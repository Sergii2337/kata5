package software.ulpgc;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public class FibonacciClient {

    private static final List<String> URLS = List.of(
            "http://localhost:9090/api/v1/fibonacci/?n=7",
            "http://localhost:9090/api/v2/fibonacci/?n=8");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration PAUSE = Duration.ofSeconds(1);

    static void main(String[] args) throws InterruptedException {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build()) {
            while (true) {
                for (String url : URLS) {
                    call(client, url);
                }
                Thread.sleep(PAUSE);
            }
        }
    }

    private static void call(HttpClient client, String url) throws InterruptedException {
        try {
            HttpResponse<String> response = client.send(request(url), HttpResponse.BodyHandlers.ofString());
            show(url, response);
        } catch (IOException e) {
            System.out.println(url + " | no response: " + e);
        }
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(RESPONSE_TIMEOUT)
                .GET()
                .build();
    }

    private static void show(String url, HttpResponse<String> response) {
        String node = response.headers().firstValue("X-Node").orElse("unknown");
        System.out.println(url + " | " + response.statusCode() + " | " + node + " | " + response.body().strip());
    }
}
