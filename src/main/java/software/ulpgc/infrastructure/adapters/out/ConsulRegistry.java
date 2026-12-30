package software.ulpgc.infrastructure.adapters.out;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class ConsulRegistry {

    private static final String REGISTER_URL = "http://localhost:8500/v1/agent/service/register";
    private static final String HOST = "host.docker.internal";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(5);
    private static final int OK = 200;

    private final String id;
    private final String serviceName;
    private final int port;

    public ConsulRegistry(String id, String serviceName, int port) {
        this.id = id;
        this.serviceName = serviceName;
        this.port = port;
    }


    public void register() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(REGISTER_URL))
                .timeout(RESPONSE_TIMEOUT)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json()))
                .build();

        try (HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build()) {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != OK) {
                throw new IOException("Consul responded with code " + response.statusCode() + ": " + response.body());
            }
        }
    }

    private String json(){
        return new Gson().toJson(Map.of(
                "ID", id,
                "Name", serviceName,
                "Address", HOST,
                "Port", port,
                "Check", Map.of(
                        "HTTP", "http://" + HOST + ":" + port + "/health",
                        "Interval", "5s",
                        "Timeout", "2s")));
    }
}
