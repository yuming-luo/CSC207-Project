package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class SpotifyNowPlaying {
    public static final String REDIRECT_URI = "http://127.0.0.1:8765/spotify-callback";

    private static final URI TOKEN_URL = URI.create("https://accounts.spotify.com/api/token");
    private static final URI PLAYBACK_URL = URI.create("https://api.spotify.com/v1/me/player/currently-playing");
    private static final Duration TIMEOUT = Duration.ofSeconds(8);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final SecureRandom random = new SecureRandom();
    private final String clientId;
    private String accessToken;
    private String refreshToken;
    private Instant expiresAt;

    public SpotifyNowPlaying(String clientId) {
        this.clientId = clientId;
    }

    public void connect(Consumer<String> openBrowser) throws IOException, InterruptedException {
        String verifier = randomToken();
        String state = randomToken();
        CompletableFuture<String> callback = new CompletableFuture<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8765), 0);
        server.createContext("/spotify-callback", exchange -> receiveCode(exchange, state, callback));
        server.start();

        try {
            String authorization = form(Map.of(
                    "client_id", clientId,
                    "response_type", "code",
                    "redirect_uri", REDIRECT_URI,
                    "code_challenge_method", "S256",
                    "code_challenge", challenge(verifier),
                    "scope", "user-read-currently-playing",
                    "state", state));
            openBrowser.accept("https://accounts.spotify.com/authorize?" + authorization);
            String code = callback.get(120, TimeUnit.SECONDS);
            requestToken(Map.of("grant_type", "authorization_code", "client_id", clientId,
                    "code", code, "redirect_uri", REDIRECT_URI, "code_verifier", verifier));
        } catch (TimeoutException exception) {
            throw new IOException("Spotify sign-in timed out. Try again.", exception);
        } catch (ExecutionException exception) {
            throw new IOException("Spotify access was not granted. Try again.", exception);
        } finally {
            server.stop(0);
        }
    }

    private static void receiveCode(HttpExchange exchange, String expectedState,
                                    CompletableFuture<String> callback) throws IOException {
        int status = 400;
        String message = "Invalid Spotify callback.";
        String code = null;
        boolean denied = false;

        try {
            URI uri = exchange.getRequestURI();
            if ("GET".equals(exchange.getRequestMethod()) && "/spotify-callback".equals(uri.getPath())) {
                Map<String, String> parameters = queryParameters(uri.getRawQuery());
                if (expectedState.equals(parameters.get("state"))) {
                    code = parameters.get("code");
                    denied = code == null;
                    status = 200;
                    message = denied ? "Spotify authorization was cancelled."
                            : "You can close this tab and return to Study Nook.";
                }
            }

            byte[] body = message.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
        } finally {
            exchange.close();
            if (denied) {
                callback.completeExceptionally(new IOException("Spotify authorization was cancelled."));
            } else if (code != null) {
                callback.complete(code);
            }
        }
    }

    public String getTrack() throws IOException, InterruptedException {
        if (!Instant.now().isBefore(expiresAt)) {
            if (refreshToken == null) {
                throw new IOException("Spotify authorization expired. Reconnect to continue.");
            }
            requestToken(Map.of("grant_type", "refresh_token", "client_id", clientId,
                    "refresh_token", refreshToken));
        }

        HttpRequest request = HttpRequest.newBuilder(PLAYBACK_URL).timeout(TIMEOUT)
                .header("Authorization", "Bearer " + accessToken).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 204) {
            return "Nothing playing";
        }
        if (response.statusCode() == 401 || response.statusCode() == 403) {
            throw new IOException("Spotify denied playback access. Check the app's user access and reconnect.");
        }
        if (response.statusCode() == 429) {
            throw new IOException("Spotify is limiting requests. Try again shortly.");
        }
        if (response.statusCode() != 200) {
            throw new IOException("Spotify playback is temporarily unavailable.");
        }

        JSONObject playback = new JSONObject(response.body());
        JSONObject track = playback.optJSONObject("item");
        if (track == null || !playback.optBoolean("is_playing")) {
            return "Nothing playing";
        }

        List<String> artists = new ArrayList<>();
        JSONArray list = track.optJSONArray("artists");
        if (list != null) {
            for (int index = 0; index < list.length(); index++) {
                artists.add(list.getJSONObject(index).getString("name"));
            }
        }
        String title = track.optString("name", "Unknown track");
        return artists.isEmpty() ? title : title + " — " + String.join(", ", artists);
    }

    private void requestToken(Map<String, String> values) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(TOKEN_URL).timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form(values))).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Spotify authorization failed. Check the app setup and reconnect.");
        }
        JSONObject token = new JSONObject(response.body());
        accessToken = token.getString("access_token");
        refreshToken = token.optString("refresh_token", refreshToken);
        expiresAt = Instant.now().plusSeconds(Math.max(1, token.getInt("expires_in") - 30));
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String challenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String form(Map<String, String> parameters) {
        return parameters.entrySet().stream()
                .map(entry -> URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    private static Map<String, String> queryParameters(String query) {
        Map<String, String> parameters = new HashMap<>();
        if (query != null) {
            for (String pair : query.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    parameters.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                            URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                }
            }
        }
        return parameters;
    }
}
