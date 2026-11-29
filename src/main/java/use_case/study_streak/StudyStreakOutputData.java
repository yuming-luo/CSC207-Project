package use_case.study_streak;

/**
 * Output data containing calculated study streak information.
 */
public class StudyStreakOutputData {

    private final int currentStreak;
    private final int longestStreak;

    public StudyStreakOutputData(int currentStreak,
                                 int longestStreak) {
        if (currentStreak < 0 || longestStreak < 0) {
            throw new IllegalArgumentException(
                    "Streak counts cannot be negative");
        }

        if (currentStreak > longestStreak) {
            throw new IllegalArgumentException(
                    "Current streak cannot exceed longest streak");
        }

        this.currentStreak = currentStreak;
        this.longestStreak = longestStreak;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public int getLongestStreak() {
        return longestStreak;
    }
}
