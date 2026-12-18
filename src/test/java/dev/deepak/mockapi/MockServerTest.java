package dev.deepak.mockapi;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.*;
import java.nio.file.Paths;

public class MockServerTest {
    private static void check(String pattern, String path, boolean expected) {
        if (MockServer.matches(pattern, path) != expected) throw new AssertionError(path);
    }

    public static void main(String[] args) throws Exception {
        check("/users/:id", "/users/42", true);
        check("/users/:id", "/users/", false);
        check("/users/:id", "/users/42/", false);
        check("/users/:id", "/users", false);
        check("/users/:id", "/orders/42", false);
        check("/teams/:team/users/:id", "/teams/red/users/42", true);
        check("/teams/:team/users/:id", "/teams//users/42", false);
        check("/v1.0/:name", "/v1x0/item", false);
        check("/users", "/users/", false);

        HttpServer server = MockServer.start(Paths.get("samples/routes.json"), 0);
        try {
            HttpClient client = HttpClient.newHttpClient();
            URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/users/42?q=a");
            HttpResponse<String> get = client.send(HttpRequest.newBuilder(uri).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (get.statusCode() != 200 || !get.body().contains("Sample user")) throw new AssertionError(get);
            HttpRequest post = HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.noBody()).build();
            if (client.send(post, HttpResponse.BodyHandlers.discarding()).statusCode() != 404) throw new AssertionError();
        } finally {
            server.stop(0);
        }
    }
}
