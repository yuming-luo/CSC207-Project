package use_case.study_streak;

import entity.DailyStudyGoalResult;
import entity.GoalType;
import entity.StudyGoal;
import entity.StudyStreak;

import use_case.set_study_goal.SetStudyGoalDataAccessInterface;
import use_case.study_goal_progress.StudyGoalMinutesCalculator;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Interactor for retrieving daily study streak information.
 */
public class StudyStreakInteractor implements StudyStreakInputBoundary {

    private final StudyStreakDataAccessInterface streakDataAccess;
    private final SetStudyGoalDataAccessInterface goalDataAccess;
    private final StudyGoalMinutesCalculator minutesCalculator;
    private final StudyStreakCalculator streakCalculator;
    private final StudyStreakOutputBoundary outputBoundary;

    private final DailyGoalTargetHistoryDataAccessInterface targetHistoryDao;

    /**
     * Existing constructor retained for compatibility with tests.
     */
    public StudyStreakInteractor(
            StudyStreakDataAccessInterface streakDataAccess,
            SetStudyGoalDataAccessInterface goalDataAccess,
            StudyGoalMinutesCalculator minutesCalculator,
            StudyStreakCalculator streakCalculator,
            StudyStreakOutputBoundary outputBoundary) {

        this(streakDataAccess, goalDataAccess, minutesCalculator,
                streakCalculator, outputBoundary, null);
    }

    /**
     * Constructor with historical daily goal tracking.
     */
    public StudyStreakInteractor(
            StudyStreakDataAccessInterface streakDataAccess,
            SetStudyGoalDataAccessInterface goalDataAccess,
            StudyGoalMinutesCalculator minutesCalculator,
            StudyStreakCalculator streakCalculator,
            StudyStreakOutputBoundary outputBoundary,
            DailyGoalTargetHistoryDataAccessInterface targetHistoryDao) {

        if (streakDataAccess == null || goalDataAccess == null
                || minutesCalculator == null || streakCalculator == null
                || outputBoundary == null) {
            throw new IllegalArgumentException(
                    "Interactor dependencies cannot be null");
        }

        this.streakDataAccess = streakDataAccess;
        this.goalDataAccess = goalDataAccess;
        this.minutesCalculator = minutesCalculator;
        this.streakCalculator = streakCalculator;
        this.outputBoundary = outputBoundary;
        this.targetHistoryDao = targetHistoryDao;
    }

    @Override
    public void execute(LocalDate referenceDate) {
        if (referenceDate == null) {
            throw new IllegalArgumentException(
                    "Reference date cannot be null");
        }

        // Finalize completed days before calculating streaks.
        finalizePastDays(referenceDate);

        // Retrieve the currently saved daily goal.
        StudyGoal dailyGoal = goalDataAccess.getGoal(GoalType.DAILY);

        boolean todayGoalMet = false;

        if (dailyGoal != null) {
            int completedMinutes = minutesCalculator.getCompletedMinutes(
                    GoalType.DAILY, referenceDate);

            todayGoalMet =
                    completedMinutes >= dailyGoal.getTargetMinutes();
        }

        // Calculate streaks using finalized historical results.
        StudyStreak streak = streakCalculator.calculate(
                streakDataAccess.getFinalizedResults(),
                referenceDate,
                todayGoalMet);

        // Send the calculated values to the Presenter.
        StudyStreakOutputData outputData = new StudyStreakOutputData(
                streak.getCurrentStreak(),
                streak.getLongestStreak());

        outputBoundary.presentStreak(outputData);
    }

    /**
     * Records results for completed days that have not been finalized.
     *
     * @param referenceDate the current date
     */
    private void finalizePastDays(LocalDate referenceDate) {
        // Historical tracking is optional for older tests.
        if (targetHistoryDao == null) {
            return;
        }

        LocalDate firstDate = targetHistoryDao.getFirstRecordedDate();

        if (firstDate == null) {
            return;
        }

        Set<LocalDate> finalizedDates = new HashSet<>();

        for (DailyStudyGoalResult result :
                streakDataAccess.getFinalizedResults()) {
            finalizedDates.add(result.getDate());
        }

        // Finalize past days only, never the current day.
        for (LocalDate date = firstDate;
             date.isBefore(referenceDate);
             date = date.plusDays(1)) {

            if (finalizedDates.contains(date)) {
                continue;
            }

            Integer target = targetHistoryDao.getTargetForDate(date);

            // Skip days without an active DAILY goal.
            if (target == null) {
                continue;
            }

            int completedMinutes = minutesCalculator.getCompletedMinutes(
                    GoalType.DAILY, date);

            DailyStudyGoalResult result = new DailyStudyGoalResult(
                    date, target, completedMinutes);

            streakDataAccess.saveFinalizedResult(result);
            finalizedDates.add(date);
        }
    }
}
