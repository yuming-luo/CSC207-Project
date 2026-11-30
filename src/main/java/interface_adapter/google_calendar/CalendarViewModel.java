package interface_adapter.google_calendar;

import entity.CalendarEvent;
import use_case.google_calendar.CalendarOutputData.Result;
import java.util.List;

/** Last operation result and the last successfully loaded event list. */
public final class CalendarViewModel {
    public static final String VIEW_NAME = "calendar";
    private List<CalendarEvent> events = List.of();
    private Result result;
    private String message = "";

    void apply(Result result, List<CalendarEvent> events, String message) {
        if (result == Result.LOADED) {
            this.events = List.copyOf(events);
        }
        this.result = result;
        this.message = message;
    }

    public List<CalendarEvent> getEvents() { return events; }

    public Result getResult() { return result; }

    public String getMessage() { return message; }
}
