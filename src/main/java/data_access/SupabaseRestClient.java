package data_access;

import api.DatabaseSession;
import api.SupabaseAuthClient;
import api.SupabaseConfig;
import com.google.gson.*;
import okhttp3.*;

public class SupabaseRestClient {
    private static final MediaType JSON = MediaType.get("application/json");
    private final OkHttpClient client;
    private final SupabaseAuthClient auth;

    public SupabaseRestClient(OkHttpClient client) {
        this.client = client;
        this.auth = new SupabaseAuthClient(client);   // was new SupabaseAuthClient()
    }
    public JsonArray select(String table, String query) throws Exception {
        String body = call("GET", "/rest/v1/" + table + "?" + query, null);
        return JsonParser.parseString(body).getAsJsonArray();
    }

    public JsonArray insert(String table, JsonObject row) throws Exception {
        String body = call("POST", "/rest/v1/" + table, row.toString());
        return JsonParser.parseString(body).getAsJsonArray();
    }

    public void delete(String table, String filter) throws Exception {
        call("DELETE", "/rest/v1/" + table + "?" + filter, null);
    }

    private String call(String method, String path, String json) throws Exception {
        if (DatabaseSession.isExpiringSoon()) auth.refresh();

        RequestBody body = json == null ? null : RequestBody.create(json, JSON);

        Request request = new Request.Builder()
                .url(SupabaseConfig.URL + path)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Authorization", "Bearer " + DatabaseSession.accessToken())
                .header("Prefer", "return=representation")
                .method(method, body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            String text = response.body().string();
            if (!response.isSuccessful()) {
                throw new Exception("DB error: " + text);
            }
            return text;
        }
    }
}
