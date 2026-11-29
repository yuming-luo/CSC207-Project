package use_case.study_streak;

import java.time.LocalDate;

/**
 * Stores changes to daily study goal targets over time.
 */
public interface DailyGoalTargetHistoryDataAccessInterface {

    /**
     * Records a daily goal change effective on a given date.
     *
     * A null target means the daily goal was deleted.
     *
     * @param effectiveDate the date the change takes effect
     * @param targetMinutes the new target, or null if deleted
     */
    void recordTargetChange(
            LocalDate effectiveDate,
            Integer targetMinutes);

    /**
     * Returns the daily goal target effective on a given date.
     *
     * @param date the date to check
     * @return the target, or null if no daily goal existed
     */
    Integer getTargetForDate(LocalDate date);

    /**
     * Returns the date of the first recorded goal change.
     *
     * @return the first recorded date, or null if none exists
     */
    LocalDate getFirstRecordedDate();
}
