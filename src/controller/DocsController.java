package controller;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

public class DocsController implements HttpHandler {

    private static final Path HTML = Paths.get("docs", "swagger-ui.html");
    private static final Path JSON = Paths.get("docs", "openapi.json");

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String caminho = exchange.getRequestURI().getPath();
        try {
            if (caminho.equals("/openapi.json")) {
                servir(exchange, JSON, "application/json; charset=utf-8");
            } else if (caminho.equals("/docs") || caminho.equals("/docs/")) {
                servir(exchange, HTML, "text/html; charset=utf-8");
            } else {
                responder(exchange, 404, "não encontrado");
            }
        } catch (Exception e) {
            e.printStackTrace();
            responder(exchange, 500, "erro: " + e.getMessage());
        }
    }

    private void servir(HttpExchange exchange, Path arquivo, String contentType) throws IOException {
        byte[] bytes = Files.readAllBytes(arquivo);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void responder(HttpExchange exchange, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
