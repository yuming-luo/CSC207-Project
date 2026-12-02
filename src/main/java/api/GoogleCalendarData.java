package api;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.CalendarListEntry;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.Events;
import entity.CalendarEvent;
import use_case.google_calendar.CalendarEventDataAccessInterface;
import use_case.google_calendar.CalendarAccessException;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.time.*;
import java.util.*;

public class GoogleCalendarData implements CalendarEventDataAccessInterface {
    /**
     * Application name.
     */
    private static final String APPLICATION_NAME = "Study Nook";
    /**
     * Global instance of the JSON factory.
     */
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    /**
     * Directory to store authorization tokens for this application.
     */
    private static final String TOKENS_DIRECTORY_PATH = "tokens";

    /**
     * Global instance of the scopes required by this quickstart.
     * If modifying these scopes, delete your previously saved tokens/ folder.
     */
    private static final List<String> SCOPES = Collections.singletonList(CalendarScopes.CALENDAR);
    private static final String CREDENTIALS_FILE_PATH = "/credentials.json";

    private static final Duration UPCOMING_WINDOW = Duration.ofDays(30);
    private static final String UNTITLED = "(No title)";
    private static final Set<String> WRITE_ROLES = Set.of("owner", "writer");

    private final NetHttpTransport transport;

    public GoogleCalendarData() {
        try {
            transport = GoogleNetHttpTransport.newTrustedTransport();
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("Failed to connect calendar", e);
        }
    }

    /**
     * Creates an authorized Credential object.
     *
     * @param HTTP_TRANSPORT The network HTTP Transport.
     * @return An authorized Credential object.
     * @throws IOException If the credentials.json file cannot be found.
     */
    private static Credential getCredentials(final NetHttpTransport HTTP_TRANSPORT, String userid)
            throws IOException {
        // Load client secrets.
        InputStream in = GoogleCalendarData.class.getResourceAsStream(CREDENTIALS_FILE_PATH);
        if (in == null) {
            throw new FileNotFoundException("Resource not found: " + CREDENTIALS_FILE_PATH);
        }
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        // Build flow and trigger user authorization request.
        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new java.io.File(TOKENS_DIRECTORY_PATH)))
                .setAccessType("offline")
                .build();
        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
        //returns an authorized Credential object.
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize(userid);

    }

    private Calendar getClient(String userId) throws IOException {
        return new Calendar.Builder(transport, JSON_FACTORY, getCredentials(transport, userId))
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    // read methods

    public List<CalendarEvent> getUpcomingEvents(String userId) {
        Instant now = Instant.now();
        return getEvents(userId, now, now.plus(UPCOMING_WINDOW));
    }

    public List<CalendarEvent> getEvents(String userId, Instant startInclusive, Instant endExclusive) {
        try {
            Calendar client = getClient(userId);
            com.google.api.client.util.DateTime timeMin =
                    new com.google.api.client.util.DateTime(startInclusive.toEpochMilli());
            com.google.api.client.util.DateTime timeMax =
                    new com.google.api.client.util.DateTime(endExclusive.toEpochMilli());

            List<CalendarEvent> result = new ArrayList<>();
            String calendarPageToken = null;
            do {
                var calendars = client.calendarList().list().setPageToken(calendarPageToken).execute();
                if (calendars.getItems() != null) {
                    for (CalendarListEntry calendar : calendars.getItems()) {
                        result.addAll(listCalendarEvents(client, calendar, timeMin, timeMax));
                    }
                }
                calendarPageToken = calendars.getNextPageToken();
            } while (calendarPageToken != null);

            return result;
        } catch (IOException e) {
            throw new CalendarAccessException("Failed to retrieve calendar events", e);
        }
    }

    private List<CalendarEvent> listCalendarEvents(Calendar client, CalendarListEntry calendar,
                                                   DateTime timeMin, DateTime timeMax) throws IOException {
        List<CalendarEvent> events = new ArrayList<>();
        String pageToken = null;
        do {
            Events page = client.events().list(calendar.getId())
                    .setTimeMin(timeMin)
                    .setTimeMax(timeMax)
                    .setSingleEvents(true)
                    .setOrderBy("startTime")
                    .setShowDeleted(false)
                    .setPageToken(pageToken)
                    .execute();
            if (page.getItems() != null) {
                for (Event event : page.getItems()) {
                    if ("cancelled".equals(event.getStatus()) || event.getId() == null
                            || event.getStart() == null || event.getEnd() == null) {
                        continue;
                    }
                    events.add(toEntity(calendar, event));
                }
            }
            pageToken = page.getNextPageToken();
        } while (pageToken != null);
        return events;
    }

    // write methods

    public CalendarEvent createEvent(String userId, CalendarEvent event) {
        try {
            Calendar client = getClient(userId);
            CalendarListEntry calendar = requireWritableCalendar(client, event.getCalendarId());

            Event created = client.events().insert(event.getCalendarId(), toGoogleEvent(event)).execute();
            return toEntity(calendar, created);
        } catch (IOException e) {
            throw new CalendarAccessException("Failed to create calendar event", e);
        }
    }


    public CalendarEvent updateEvent(String userId, CalendarEvent event) {
        try {
            Calendar client = getClient(userId);
            String calendarId = event.getCalendarId();
            String eventId = event.getEventId();

            if (eventId == null || eventId.isBlank()) {
                throw new CalendarAccessException("An exact event ID is required.");
            }

            CalendarListEntry calendar = requireWritableCalendar(client, calendarId);
            if (!isEventWritable(client.events().get(calendarId, eventId).execute())) {
                throw new CalendarAccessException("This event cannot be modified.");
            }

            Event patch = new Event()
                    .setSummary(event.getTitle())
                    .setDescription(event.getDescription())
                    .setStart(toEventDateTime(event, true))
                    .setEnd(toEventDateTime(event, false));

            Event updated = client.events().patch(calendarId, eventId, patch).execute();
            return toEntity(calendar, updated);
        } catch (IOException e) {
            throw new CalendarAccessException("Failed to update calendar event", e);
        }

    }

    public void deleteEvent(String userId, String calendarId, String eventId) {
        try {
            Calendar client = getClient(userId);
            if (calendarId == null || calendarId.isBlank()) {
                throw new CalendarAccessException("A calendar ID is required.");
            }

            if (eventId == null || eventId.isBlank()) {
                throw new CalendarAccessException("An exact event ID is required.");
            }

            requireWritableCalendar(client, calendarId);
            Event existing = client.events().get(calendarId, eventId).execute();
            if (!isEventWritable(existing)) {
                throw new CalendarAccessException("This event cannot be modified.");
            }            if (existing.getRecurrence() != null && !existing.getRecurrence().isEmpty()) {
                throw new CalendarAccessException("Failed to delete a recurring event; target a single occurrence.");
            }

            client.events().delete(calendarId, eventId).execute(); // exact ID only, never the parent series
        } catch (IOException e) {
            throw new CalendarAccessException("Failed to delete calendar event", e);
        }
    }

    // helper functions to check whether event or calendar is writable or not

    private CalendarListEntry requireWritableCalendar(Calendar client, String calendarId) throws IOException {
        CalendarListEntry calendar = client.calendarList().get(calendarId).execute();
        if (!WRITE_ROLES.contains(calendar.getAccessRole())) {
            throw new CalendarAccessException("You do not have permission to modify this calendar.");
        }
        return calendar;
    }

    private boolean isEventWritable(Event event) {
        boolean defaultType = event.getEventType() == null || "default".equals(event.getEventType());
        boolean locked = Boolean.TRUE.equals(event.getLocked());
        return event.getId() != null && defaultType && !locked && !"cancelled".equals(event.getStatus());
    }

    // helper functions to convert between Google event class and our own event entity class

    private CalendarEvent toEntity(CalendarListEntry calendar, Event event) {
        ZoneId calendarZone = calendar.getTimeZone() != null
                ? ZoneId.of(calendar.getTimeZone()) : ZoneId.systemDefault();
        boolean writable = WRITE_ROLES.contains(calendar.getAccessRole()) && isEventWritable(event);

        EventDateTime start = event.getStart();
        EventDateTime end = event.getEnd();
        boolean allDay = start.getDate() != null;

        ZonedDateTime startTime;
        ZonedDateTime endTime;
        if (allDay) {
            startTime = LocalDate.parse(start.getDate().toStringRfc3339()).atStartOfDay(calendarZone);
            endTime = LocalDate.parse(end.getDate().toStringRfc3339()).atStartOfDay(calendarZone);
        } else {
            ZoneId zone = start.getTimeZone() != null ? ZoneId.of(start.getTimeZone()) : calendarZone;
            startTime = Instant.ofEpochMilli(start.getDateTime().getValue()).atZone(zone);
            endTime = Instant.ofEpochMilli(end.getDateTime().getValue()).atZone(zone);
        }
        if (!endTime.isAfter(startTime)) {
            endTime = startTime.plusMinutes(1);
        }

        String title = event.getSummary() == null || event.getSummary().isBlank()
                ? UNTITLED : event.getSummary();

        return new CalendarEvent(event.getId(), calendar.getId(), title, event.getDescription(),
                startTime, endTime, allDay, writable, writable);
    }

    private Event toGoogleEvent(CalendarEvent event) {
        return new Event()
                .setSummary(event.getTitle())
                .setDescription(event.getDescription())
                .setStart(toEventDateTime(event, true))
                .setEnd(toEventDateTime(event, false));
    }

    private EventDateTime toEventDateTime(CalendarEvent event, boolean isStart) {
        ZonedDateTime time = isStart ? event.getStartTime() : event.getEndTime();
        EventDateTime result = new EventDateTime();
        if (event.isAllDay()) {
            // End stays exclusive: an event on Dec 5 only is start Dec 5, end Dec 6.
            result.setDate(new com.google.api.client.util.DateTime(time.toLocalDate().toString()));
        } else {
            result.setDateTime(new com.google.api.client.util.DateTime(time.toInstant().toEpochMilli()));
            if (!(time.getZone() instanceof ZoneOffset)) { // Google needs an IANA zone, not "+01:00"
                result.setTimeZone(time.getZone().getId());
            }
        }
        return result;
    }
}
