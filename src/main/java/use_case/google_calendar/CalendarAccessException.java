package use_case.google_calendar;

/** An adapter failure with a message safe to display in StudyNook. */
public final class CalendarAccessException extends RuntimeException {
    public CalendarAccessException(String message) {
        super(message);
    }
}
