package com.myframework.web;

import com.myframework.annotations.MyAutowired;
import com.myframework.annotations.MyComponent;
import com.myframework.annotations.MyPostConstruct;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

@MyComponent
public class MyHttpServer {

    @MyAutowired
    private DispatcherServlet dispatcher;

    private HttpServer server;

    @MyPostConstruct
    public void init() {
        System.out.println("  ✅ MyHttpServer инициализирован");
    }

    public void start(int port) {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);

            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                String method = exchange.getRequestMethod();

                System.out.println("📨 " + method + " " + path);

                if (isStaticFile(path)) {
                    serveStaticFile(exchange, path);
                    return;
                }

                // Получаем Accept заголовок для content negotiation
                String acceptHeader = exchange.getRequestHeaders().getFirst("Accept");
                if (acceptHeader == null) {
                    acceptHeader = "application/json";
                }

                String query = exchange.getRequestURI().getQuery();
                String body = new String(exchange.getRequestBody().readAllBytes());

                String response = dispatcher.dispatch(method, path, query, body, acceptHeader);

                // Устанавливаем правильный Content-Type
                if (acceptHeader.contains("application/xml")) {
                    exchange.getResponseHeaders().set("Content-Type", "application/xml; charset=UTF-8");
                } else {
                    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                }

                exchange.sendResponseHeaders(200, response.getBytes(StandardCharsets.UTF_8).length);
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes(StandardCharsets.UTF_8));
                os.close();
                exchange.close();
            });

            server.setExecutor(null);
            server.start();
            System.out.println("🌐 HTTP сервер запущен на порту: " + port);
            System.out.println("📄 Статические файлы: http://localhost:" + port + "/index.html");
            System.out.println("📡 API эндпоинты: http://localhost:" + port + "/users");
            System.out.println("📝 Поддерживаются форматы: JSON (default) и XML (Accept: application/xml)");

        } catch (Exception e) {
            throw new RuntimeException("Failed to start server", e);
        }
    }

    private boolean isStaticFile(String path) {
        return path.endsWith(".html") ||
                path.endsWith(".css") ||
                path.endsWith(".js") ||
                path.endsWith(".ico") ||
                path.equals("/") ||
                path.equals("/index.html");
    }

    private void serveStaticFile(HttpExchange exchange, String path) {
        try {
            String filePath = path;
            if (path.equals("/")) {
                filePath = "/index.html";
            }

            InputStream is = getClass().getResourceAsStream("/static" + filePath);

            if (is == null) {
                String notFound = "<h1>404 Not Found</h1><p>File not found: " + filePath + "</p>";
                exchange.sendResponseHeaders(404, notFound.length());
                OutputStream os = exchange.getResponseBody();
                os.write(notFound.getBytes());
                os.close();
                exchange.close();
                return;
            }

            String contentType = getContentType(filePath);
            exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");

            byte[] content = is.readAllBytes();
            exchange.sendResponseHeaders(200, content.length);
            OutputStream os = exchange.getResponseBody();
            os.write(content);
            os.close();
            exchange.close();

            System.out.println("  ✅ Отдан статический файл: " + filePath);

        } catch (Exception e) {
            System.err.println("  ❌ Ошибка при отдаче статического файла: " + e.getMessage());
            try {
                String error = "<h1>500 Internal Server Error</h1>";
                exchange.sendResponseHeaders(500, error.length());
                OutputStream os = exchange.getResponseBody();
                os.write(error.getBytes());
                os.close();
                exchange.close();
            } catch (Exception ex) {
                // игнорируем
            }
        }
    }

    private String getContentType(String filePath) {
        if (filePath.endsWith(".html")) return "text/html";
        if (filePath.endsWith(".css")) return "text/css";
        if (filePath.endsWith(".js")) return "application/javascript";
        if (filePath.endsWith(".json")) return "application/json";
        if (filePath.endsWith(".png")) return "image/png";
        if (filePath.endsWith(".jpg") || filePath.endsWith(".jpeg")) return "image/jpeg";
        if (filePath.endsWith(".ico")) return "image/x-icon";
        return "text/plain";
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            System.out.println("🛑 HTTP сервер остановлен");
        }
    }
}