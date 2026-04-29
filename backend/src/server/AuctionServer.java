package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import services.AuctionService;
import services.FileHandler;
import models.User;
import models.AuctionItem;
import models.Bid;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Lightweight HTTP server for the Auction House API.
 * Uses Java's built-in HttpServer (no external dependencies).
 * Demonstrates OOP with inner handler classes and composition.
 * 
 * Serves both the REST API and static frontend files.
 */
public class AuctionServer {
    private final HttpServer server;
    private final AuctionService auctionService;
    private final String frontendDir;
    private static final int PORT = 5500;

    /**
     * Constructs the server, initializes services, and registers routes.
     */
    public AuctionServer() throws IOException {
        // Initialize file-based persistence
        String dataDir = System.getProperty("user.dir") + File.separator + "data";
        FileHandler fileHandler = new FileHandler(dataDir);
        this.auctionService = new AuctionService(fileHandler);

        // Resolve frontend directory (go up two levels from backend/src to project root)
        this.frontendDir = Paths.get(System.getProperty("user.dir")).getParent().getParent().toString() + File.separator + "frontend";

        // Create HTTP server
        server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Register API routes
        server.createContext("/api/auth/login", new LoginHandler());
        server.createContext("/api/auth/register", new RegisterHandler());
        server.createContext("/api/auth/google", new GoogleAuthHandler());
        server.createContext("/api/users", new UsersHandler());
        server.createContext("/api/items", new ItemsHandler());
        server.createContext("/api/bids", new BidsHandler());
        server.createContext("/api/stats", new StatsHandler());

        // Serve static frontend files
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(null);
        System.out.println("===========================================");
        System.out.println("  AUCTION HOUSE SERVER");
        System.out.println("  Running on http://localhost:" + PORT);
        System.out.println("  Frontend: " + frontendDir);
        System.out.println("  Data Dir: " + dataDir);
        System.out.println("===========================================");
    }

    /**
     * Starts the server.
     */
    public void start() {
        server.start();
        System.out.println("Server started successfully on port " + PORT);
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Adds CORS headers to every response.
     */
    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    /**
     * Sends a JSON response.
     */
    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        addCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Reads the request body as a string.
     */
    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    /**
     * Parses a simple JSON string into a Map (lightweight, no external libs).
     */
    private Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null || json.isEmpty()) return map;
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);

        // Simple key-value parser for flat JSON
        String[] pairs = json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        for (String pair : pairs) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                String key = kv[0].trim().replaceAll("^\"|\"$", "");
                String value = kv[1].trim().replaceAll("^\"|\"$", "");
                map.put(key, value);
            }
        }
        return map;
    }

    /**
     * Escapes a string for JSON output.
     */
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    /**
     * Converts a User to a JSON string (excluding password).
     */
    private String userToJson(User user) {
        return String.format("{\"id\":\"%s\",\"username\":\"%s\",\"email\":\"%s\",\"fullName\":\"%s\",\"role\":\"%s\",\"balance\":%.2f,\"createdAt\":%d}",
                escapeJson(user.getId()), escapeJson(user.getUsername()), escapeJson(user.getEmail()),
                escapeJson(user.getFullName()), escapeJson(user.getRole()), user.getBalance(), user.getCreatedAt());
    }

    /**
     * Converts an AuctionItem to a JSON string.
     */
    private String itemToJson(AuctionItem item) {
        // Get seller info
        User seller = auctionService.getUserById(item.getSellerId());
        String sellerName = seller != null ? seller.getFullName() : "Unknown";

        return String.format("{\"id\":\"%s\",\"title\":\"%s\",\"description\":\"%s\",\"category\":\"%s\",\"imageUrl\":\"%s\",\"sellerId\":\"%s\",\"sellerName\":\"%s\",\"startingPrice\":%.2f,\"currentBid\":%.2f,\"highestBidderId\":\"%s\",\"status\":\"%s\",\"startTime\":%d,\"endTime\":%d,\"totalBids\":%d}",
                escapeJson(item.getId()), escapeJson(item.getTitle()), escapeJson(item.getDescription()),
                escapeJson(item.getCategory()), escapeJson(item.getImageUrl()), escapeJson(item.getSellerId()),
                escapeJson(sellerName), item.getStartingPrice(), item.getCurrentBid(),
                escapeJson(item.getHighestBidderId()), escapeJson(item.getStatus()),
                item.getStartTime(), item.getEndTime(), item.getTotalBids());
    }

    /**
     * Converts a Bid to a JSON string.
     */
    private String bidToJson(Bid bid) {
        return String.format("{\"id\":\"%s\",\"itemId\":\"%s\",\"bidderId\":\"%s\",\"bidderName\":\"%s\",\"amount\":%.2f,\"timestamp\":%d}",
                escapeJson(bid.getId()), escapeJson(bid.getItemId()), escapeJson(bid.getBidderId()),
                escapeJson(bid.getBidderName()), bid.getAmount(), bid.getTimestamp());
    }

    // ==================== HANDLER CLASSES ====================

    /**
     * Handles POST /api/auth/login
     */
    private class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            Map<String, String> body = parseJson(readBody(exchange));
            String username = body.get("username");
            String password = body.get("password");

            if (username == null || password == null) {
                sendJson(exchange, 400, "{\"error\":\"Username and password are required\"}");
                return;
            }

            User user = auctionService.loginUser(username, password);
            if (user != null) {
                sendJson(exchange, 200, "{\"success\":true,\"user\":" + userToJson(user) + "}");
            } else {
                sendJson(exchange, 401, "{\"error\":\"Invalid username or password\"}");
            }
        }
    }

    /**
     * Handles POST /api/auth/register
     */
    private class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            Map<String, String> body = parseJson(readBody(exchange));
            String username = body.get("username");
            String password = body.get("password");
            String email = body.get("email");
            String fullName = body.get("fullName");
            String role = body.getOrDefault("role", "bidder");

            if (username == null || password == null || email == null || fullName == null) {
                sendJson(exchange, 400, "{\"error\":\"All fields are required\"}");
                return;
            }

            User user = auctionService.registerUser(username, password, email, fullName, role);
            if (user != null) {
                sendJson(exchange, 201, "{\"success\":true,\"user\":" + userToJson(user) + "}");
            } else {
                sendJson(exchange, 409, "{\"error\":\"Username already exists\"}");
            }
        }
    }

    /**
     * Handles POST /api/auth/google — Google Sign-In token verification.
     * Verifies the ID token with Google's tokeninfo endpoint (no external libs).
     * Creates a new user or logs in an existing one based on Google profile.
     */
    private class GoogleAuthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            Map<String, String> body = parseJson(readBody(exchange));
            String idToken = body.get("credential");

            if (idToken == null || idToken.isEmpty()) {
                sendJson(exchange, 400, "{\"error\":\"Google credential token is required\"}");
                return;
            }

            // Verify the token with Google's tokeninfo endpoint
            try {
                URL url = new URL("https://oauth2.googleapis.com/tokeninfo?id_token=" + idToken);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    sendJson(exchange, 401, "{\"error\":\"Invalid Google token\"}");
                    return;
                }

                // Read Google's response
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                // Parse the Google token info
                Map<String, String> tokenInfo = parseJson(sb.toString());
                String email = tokenInfo.get("email");
                String name = tokenInfo.get("name");
                String googleId = tokenInfo.get("sub");

                if (email == null || email.isEmpty()) {
                    sendJson(exchange, 401, "{\"error\":\"Could not retrieve email from Google\"}");
                    return;
                }

                // Use name from token, fallback to email prefix
                if (name == null || name.isEmpty()) {
                    name = email.split("@")[0];
                }

                // Check if user with this email already exists
                List<User> allUsers = auctionService.getAllUsers();
                User existingUser = null;
                for (User u : allUsers) {
                    if (email.equals(u.getEmail())) {
                        existingUser = u;
                        break;
                    }
                }

                if (existingUser != null) {
                    // User exists — log them in
                    sendJson(exchange, 200, "{\"success\":true,\"user\":" + userToJson(existingUser) + "}");
                } else {
                    // Create new user from Google profile
                    String username = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "_");
                    // Ensure unique username by appending google ID suffix
                    String uniqueUsername = username + "_g" + googleId.substring(0, Math.min(4, googleId.length()));
                    String randomPassword = "google_" + UUID.randomUUID().toString().substring(0, 8);

                    User newUser = auctionService.registerUser(
                            uniqueUsername, randomPassword, email, name, "bidder");

                    if (newUser != null) {
                        sendJson(exchange, 201, "{\"success\":true,\"user\":" + userToJson(newUser) + "}");
                    } else {
                        sendJson(exchange, 500, "{\"error\":\"Failed to create account\"}");
                    }
                }

            } catch (Exception e) {
                System.err.println("Google auth error: " + e.getMessage());
                sendJson(exchange, 500, "{\"error\":\"Google authentication failed: " + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    /**
     * Handles GET /api/users and GET /api/users/{id}
     */
    private class UsersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String[] parts = path.split("/");

            if ("GET".equals(exchange.getRequestMethod())) {
                if (parts.length > 3) {
                    // GET /api/users/{id}
                    String id = parts[3];
                    User user = auctionService.getUserById(id);
                    if (user != null) {
                        sendJson(exchange, 200, userToJson(user));
                    } else {
                        sendJson(exchange, 404, "{\"error\":\"User not found\"}");
                    }
                } else {
                    // GET /api/users
                    List<User> users = auctionService.getAllUsers();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < users.size(); i++) {
                        if (i > 0) sb.append(",");
                        sb.append(userToJson(users.get(i)));
                    }
                    sb.append("]");
                    sendJson(exchange, 200, sb.toString());
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            }
        }
    }

    /**
     * Handles CRUD operations for /api/items
     */
    private class ItemsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String[] parts = path.split("/");
            String method = exchange.getRequestMethod();

            if ("GET".equals(method)) {
                String query = exchange.getRequestURI().getQuery();
                if (parts.length > 3) {
                    // GET /api/items/{id}
                    String id = parts[3];
                    AuctionItem item = auctionService.getItemById(id);
                    if (item != null) {
                        sendJson(exchange, 200, itemToJson(item));
                    } else {
                        sendJson(exchange, 404, "{\"error\":\"Item not found\"}");
                    }
                } else {
                    // GET /api/items or /api/items?category=X or /api/items?status=active
                    List<AuctionItem> items;
                    if (query != null && query.startsWith("category=")) {
                        String cat = URLDecoder.decode(query.substring(9), "UTF-8");
                        items = auctionService.getItemsByCategory(cat);
                    } else if (query != null && query.contains("status=active")) {
                        items = auctionService.getActiveItems();
                    } else if (query != null && query.startsWith("seller=")) {
                        String sellerId = URLDecoder.decode(query.substring(7), "UTF-8");
                        items = auctionService.getItemsBySeller(sellerId);
                    } else {
                        items = auctionService.getAllItems();
                    }

                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < items.size(); i++) {
                        if (i > 0) sb.append(",");
                        sb.append(itemToJson(items.get(i)));
                    }
                    sb.append("]");
                    sendJson(exchange, 200, sb.toString());
                }
            } else if ("POST".equals(method)) {
                // POST /api/items - Create new item
                Map<String, String> body = parseJson(readBody(exchange));
                String title = body.get("title");
                String description = body.get("description");
                String category = body.getOrDefault("category", "Other");
                String imageUrl = body.getOrDefault("imageUrl", "");
                String sellerId = body.get("sellerId");
                String priceStr = body.getOrDefault("startingPrice", "0");
                String durationStr = body.getOrDefault("duration", "604800000"); // 7 days default

                if (title == null || sellerId == null) {
                    sendJson(exchange, 400, "{\"error\":\"Title and sellerId are required\"}");
                    return;
                }

                double startingPrice = Double.parseDouble(priceStr);
                long duration = Long.parseLong(durationStr);

                AuctionItem item = auctionService.createItem(title, description, category, imageUrl, sellerId, startingPrice, duration);
                sendJson(exchange, 201, "{\"success\":true,\"item\":" + itemToJson(item) + "}");

            } else if ("DELETE".equals(method)) {
                if (parts.length > 3) {
                    String id = parts[3];
                    boolean deleted = auctionService.deleteItem(id);
                    if (deleted) {
                        sendJson(exchange, 200, "{\"success\":true,\"message\":\"Item deleted\"}");
                    } else {
                        sendJson(exchange, 404, "{\"error\":\"Item not found\"}");
                    }
                } else {
                    sendJson(exchange, 400, "{\"error\":\"Item ID is required\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            }
        }
    }

    /**
     * Handles bid operations at /api/bids
     */
    private class BidsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String method = exchange.getRequestMethod();
            String query = exchange.getRequestURI().getQuery();

            if ("GET".equals(method)) {
                // GET /api/bids?itemId=X or /api/bids?bidderId=X
                List<Bid> bids;
                if (query != null && query.startsWith("itemId=")) {
                    String itemId = URLDecoder.decode(query.substring(7), "UTF-8");
                    bids = auctionService.getBidsForItem(itemId);
                } else if (query != null && query.startsWith("bidderId=")) {
                    String bidderId = URLDecoder.decode(query.substring(9), "UTF-8");
                    bids = auctionService.getBidsByBidder(bidderId);
                } else {
                    bids = new ArrayList<>();
                }

                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < bids.size(); i++) {
                    if (i > 0) sb.append(",");
                    sb.append(bidToJson(bids.get(i)));
                }
                sb.append("]");
                sendJson(exchange, 200, sb.toString());

            } else if ("POST".equals(method)) {
                // POST /api/bids - Place a bid
                Map<String, String> body = parseJson(readBody(exchange));
                String itemId = body.get("itemId");
                String bidderId = body.get("bidderId");
                String amountStr = body.getOrDefault("amount", "0");

                if (itemId == null || bidderId == null) {
                    sendJson(exchange, 400, "{\"error\":\"itemId and bidderId are required\"}");
                    return;
                }

                double amount = Double.parseDouble(amountStr);
                Bid bid = auctionService.placeBid(itemId, bidderId, amount);

                if (bid != null) {
                    sendJson(exchange, 201, "{\"success\":true,\"bid\":" + bidToJson(bid) + "}");
                } else {
                    sendJson(exchange, 400, "{\"error\":\"Bid rejected. Amount must be higher than current bid and auction must be active.\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            }
        }
    }

    /**
     * Handles GET /api/stats - Returns system statistics.
     */
    private class StatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                addCorsHeaders(exchange);
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            int totalUsers = auctionService.getTotalUsers();
            int totalItems = auctionService.getTotalItems();
            int totalBids = auctionService.getTotalBids();
            int activeItems = auctionService.getActiveItems().size();
            double totalValue = auctionService.getTotalActiveValue();

            String json = String.format(
                "{\"totalUsers\":%d,\"totalItems\":%d,\"totalBids\":%d,\"activeAuctions\":%d,\"totalActiveValue\":%.2f}",
                totalUsers, totalItems, totalBids, activeItems, totalValue);

            sendJson(exchange, 200, json);
        }
    }

    /**
     * Serves static files from the frontend directory.
     * Falls back to index.html for SPA-style routing.
     */
    private class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            // Resolve file path
            Path filePath = Paths.get(frontendDir, path);
            File file = filePath.toFile();

            if (file.exists() && file.isFile()) {
                String contentType = getContentType(path);
                exchange.getResponseHeaders().set("Content-Type", contentType);

                byte[] bytes = Files.readAllBytes(filePath);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } else {
                // Serve index.html for SPA fallback
                Path indexPath = Paths.get(frontendDir, "index.html");
                if (indexPath.toFile().exists()) {
                    byte[] bytes = Files.readAllBytes(indexPath);
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                } else {
                    String msg = "404 - File not found";
                    exchange.sendResponseHeaders(404, msg.length());
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(msg.getBytes());
                    }
                }
            }
        }

        private String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html; charset=UTF-8";
            if (path.endsWith(".css")) return "text/css; charset=UTF-8";
            if (path.endsWith(".js")) return "application/javascript; charset=UTF-8";
            if (path.endsWith(".json")) return "application/json; charset=UTF-8";
            if (path.endsWith(".png")) return "image/png";
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
            if (path.endsWith(".gif")) return "image/gif";
            if (path.endsWith(".svg")) return "image/svg+xml";
            if (path.endsWith(".ico")) return "image/x-icon";
            if (path.endsWith(".woff2")) return "font/woff2";
            if (path.endsWith(".woff")) return "font/woff";
            return "application/octet-stream";
        }
    }

    // ==================== MAIN ====================

    /**
     * Entry point: Creates and starts the Auction House server.
     */
    public static void main(String[] args) {
        try {
            AuctionServer auctionServer = new AuctionServer();
            auctionServer.start();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
