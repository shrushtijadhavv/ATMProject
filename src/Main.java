import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        Bank bank = new Bank();

        int port = resolvePort(args);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/login", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, String> form = parseForm(body);
            String account = form.getOrDefault("accountNumber", "");
            String pin = form.getOrDefault("pin", "");
            Account acc = bank.authenticate(account, pin);
            if (acc != null) {
                sendJson(exchange, 200, "{\"success\":true,\"accountNumber\":\""+account+"\"}");
            } else {
                sendJson(exchange, 401, "{\"success\":false,\"message\":\"Invalid credentials\"}");
            }
        });

        server.createContext("/api/balance", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String q = exchange.getRequestURI().getQuery();
            String acc = getQuery(q, "accountNumber");
            double bal = bank.getBalance(acc);
            if (bal >= 0) sendJson(exchange, 200, "{\"balance\":"+bal+"}"); else sendJson(exchange, 404, "{\"message\":\"Account not found\"}");
        });

        server.createContext("/api/deposit", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, String> form = parseForm(body);
            boolean ok = bank.deposit(form.getOrDefault("accountNumber", ""), parseDouble(form.get("amount")));
            sendJson(exchange, ok ? 200 : 400, "{\"success\":"+ok+"}");
        });

        server.createContext("/api/withdraw", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, String> form = parseForm(body);
            boolean ok = bank.withdraw(form.getOrDefault("accountNumber", ""), parseDouble(form.get("amount")));
            sendJson(exchange, ok ? 200 : 400, "{\"success\":"+ok+"}");
        });

        server.createContext("/api/transfer", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, String> form = parseForm(body);
            boolean ok = bank.transfer(form.getOrDefault("fromAccount", ""), form.getOrDefault("toAccount", ""), parseDouble(form.get("amount")));
            sendJson(exchange, ok ? 200 : 400, "{\"success\":"+ok+"}");
        });

        server.createContext("/api/changePin", exchange -> {
            if (corsPreflight(exchange)) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { send405(exchange); return; }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            java.util.Map<String, String> form = parseForm(body);
            boolean ok = bank.changePin(form.getOrDefault("accountNumber", ""), form.getOrDefault("oldPin", ""), form.getOrDefault("newPin", ""));
            sendJson(exchange, ok ? 200 : 400, "{\"success\":"+ok+"}");
        });

        // Static files from web/
        server.createContext("/", new StaticHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("Server started on http://localhost:" + port);
    }

    private static int resolvePort(String[] args) {
        try {
            String env = System.getenv("PORT");
            if (env != null && !env.isEmpty()) return Integer.parseInt(env);
            if (args != null) {
                for (String a : args) {
                    if (a.startsWith("--port=")) {
                        return Integer.parseInt(a.substring("--port=".length()));
                    }
                }
            }
        } catch (Exception ignored) {}
        return 8080;
    }

    private static boolean corsPreflight(HttpExchange ex) throws IOException {
        // Add CORS headers for both preflight and actual requests
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return true;
        }
        return false;
    }

    private static void send405(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(405, -1);
        ex.close();
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static java.util.Map<String, String> parseForm(String body) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        if (body == null || body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            String k = urlDecode(kv[0]);
            String v = kv.length > 1 ? urlDecode(kv[1]) : "";
            map.put(k, v);
        }
        return map;
    }

    private static String urlDecode(String s) {
        try { return java.net.URLDecoder.decode(s, java.nio.charset.StandardCharsets.UTF_8); } catch (Exception e) { return s; }
    }

    private static String getQuery(String q, String key) {
        if (q == null) return null;
        for (String pair : q.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length > 0 && urlDecode(kv[0]).equals(key)) {
                return kv.length > 1 ? urlDecode(kv[1]) : "";
            }
        }
        return null;
    }

    private static double parseDouble(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return -1; }
    }

    static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";
            Path file = Path.of("web" + path);
            if (Files.exists(file) && Files.isRegularFile(file)) {
                String contentType = guessContentType(file.toString());
                byte[] bytes = Files.readAllBytes(file);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
            } else {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(404, -1);
            }
        }

        private String guessContentType(String file) {
            if (file.endsWith(".html")) return "text/html; charset=utf-8";
            if (file.endsWith(".css")) return "text/css; charset=utf-8";
            if (file.endsWith(".js")) return "application/javascript; charset=utf-8";
            if (file.endsWith(".json")) return "application/json; charset=utf-8";
            return "application/octet-stream";
        }
    }
}
