package dev.deepak.mockapi;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Mock REST API from a routes.json file, with per-route delay and random error injection.
 * Route fields: method, path, status (default 200), body, delayMs (default 0), errorRate (0..1), errorStatus (default 500).
 */
public class MockServer {

    @SuppressWarnings("unchecked")
    static Map<String, Object> m(Object o) { return (Map<String, Object>) o; }

    static double num(Map<String, Object> r, String k, double def) { return r.get(k) instanceof Double ? (Double) r.get(k) : def; }

    static boolean matches(String pattern, String path) {
        if (pattern.equals(path)) return true;
        if (!pattern.contains("/:")) return false;
        String[] parts = pattern.split("/", -1);
        String[] values = path.split("/", -1);
        if (parts.length != values.length) return false;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].startsWith(":") && parts[i].length() > 1) {
                if (values[i].isEmpty()) return false;
            } else if (!parts[i].equals(values[i])) {
                return false;
            }
        }
        return true;
    }

    public static HttpServer start(Path routesFile, int port) throws IOException {
        List<?> routes = (List<?>) MiniJson.parse(new String(Files.readAllBytes(routesFile), StandardCharsets.UTF_8));
        Random rnd = new Random();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", ex -> {
            String method = ex.getRequestMethod(), path = ex.getRequestURI().getPath();
            ex.getRequestBody().readAllBytes();
            for (Object o : routes) {
                Map<String, Object> r = m(o);
                if (!method.equalsIgnoreCase(String.valueOf(r.get("method"))) || !(r.get("path") instanceof String)
                        || !matches((String) r.get("path"), path)) continue;
                try { Thread.sleep((long) num(r, "delayMs", 0)); } catch (InterruptedException ignored) { }
                boolean fail = rnd.nextDouble() < num(r, "errorRate", 0);
                int status = fail ? (int) num(r, "errorStatus", 500) : (int) num(r, "status", 200);
                String body = fail ? "{\"error\":\"injected failure\"}" : MiniJson.write(r.get("body"));
                reply(ex, status, body);
                return;
            }
            reply(ex, 404, "{\"error\":\"no mock route for " + method + " " + path + "\"}");
        });
        server.start();
        return server;
    }

    static void reply(HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(status, b.length);
        try (OutputStream o = ex.getResponseBody()) { o.write(b); }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1) { System.err.println("Usage: MockServer <routes.json> [port]"); System.exit(2); }
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 3000;
        start(Paths.get(args[0]), port);
        System.out.println("Mock API on http://localhost:" + port);
    }
}
