package data_access;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import use_case.view_study_history.StudyHistoryEntry;
import use_case.view_study_history.StudySessionDataAccessInterface;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SupabaseStudySessionDataAccessObject
        implements StudySessionDataAccessInterface {

    private static final String TABLE = "study_sessions";

    private final SupabaseRestClient client;
    private final UUID userId;

    public SupabaseStudySessionDataAccessObject(
            SupabaseRestClient client, UUID userId) {
        this.client = client;
        this.userId = userId;
    }

    @Override
    public void addSession(StudyHistoryEntry session) {
        JsonObject row = new JsonObject();
        row.addProperty("user_id", userId.toString());
        row.addProperty("start_time", session.getStartTime().toString());
        row.addProperty("duration_minutes", session.getDurationMinutes());
        row.addProperty("drink", session.getDrink());

        try {
            client.insert(TABLE, row);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not save study session", exception);
        }
    }

    @Override
    public List<StudyHistoryEntry> getCompletedSessions() {
        String query = "select=start_time,duration_minutes,drink"
                + "&user_id=eq." + userId
                + "&order=start_time.desc";

        try {
            List<StudyHistoryEntry> sessions = new ArrayList<>();
            for (JsonElement element : client.select(TABLE, query)) {
                JsonObject row = element.getAsJsonObject();
                JsonElement drink = row.get("drink");

                sessions.add(new StudyHistoryEntry(
                        LocalDateTime.parse(row.get("start_time").getAsString()),
                        row.get("duration_minutes").getAsInt(),
                        drink == null || drink.isJsonNull() ? null : drink.getAsString()
                ));
            }
            return sessions;
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load study history", exception);
        }
    }
}