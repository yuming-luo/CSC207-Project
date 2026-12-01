package api;

import com.google.gson.*;
import okhttp3.*;

public class SupabaseAuthClient {
    private static final MediaType JSON = MediaType.get("application/json");
    private final OkHttpClient client;

    public SupabaseAuthClient(OkHttpClient client) {
        this.client = client;
    }

    public void signUp(String username, String password) throws Exception {
        JsonObject body = credentials(username, password);

        JsonObject meta = new JsonObject();
        meta.addProperty("username", username.trim());
        body.add("data", meta);

        saveSession(post("/auth/v1/signup", body));
    }

    public void logIn(String username, String password) throws Exception {
        saveSession(post("/auth/v1/token?grant_type=password", credentials(username, password)));
    }

    public void refresh() throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("refresh_token", DatabaseSession.refreshToken());
        saveSession(post("/auth/v1/token?grant_type=refresh_token", body));
    }

    private JsonObject credentials(String username, String password) {
        JsonObject body = new JsonObject();
        body.addProperty("email", toEmail(username));
        body.addProperty("password", password);
        return body;
    }

    // Supabase doesn't support username-password only authentication so we convert username to email behind the scenes
    private String toEmail(String username) {
        String clean = username.trim().toLowerCase();

        return clean + "@studynook.app";
    }

    private JsonObject post(String path, JsonObject body) throws Exception {
        Request request = new Request.Builder()
                .url(SupabaseConfig.URL + path)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        try (Response response = client.newCall(request).execute()) {
            String text = response.body().string();
            if (!response.isSuccessful()) {
                throw new Exception("Auth failed: " + text);
            }
            return JsonParser.parseString(text).getAsJsonObject();
        }
    }

    private void saveSession(JsonObject res) {
        DatabaseSession.set(
                res.get("access_token").getAsString(),
                res.get("refresh_token").getAsString(),
                res.getAsJsonObject("user").get("id").getAsString(),
                res.get("expires_in").getAsLong());
    }
}
