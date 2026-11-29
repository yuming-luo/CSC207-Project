package interface_adapter.study_streak;

/**
 * Stores study streak information for the GUI.
 */
public class StudyStreakState {

    private final int currentStreak;
    private final int longestStreak;

    /**
     * Creates a state containing the calculated streak values.
     *
     * @param currentStreak the current consecutive study days
     * @param longestStreak the highest streak achieved
     */
    public StudyStreakState(int currentStreak, int longestStreak) {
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

    /**
     * Checks whether a streak achievement has been unlocked.
     *
     * @param requiredDays the number of days required
     * @return true if the achievement is unlocked
     */
    public boolean isAchievementUnlocked(int requiredDays) {
        if (requiredDays <= 0) {
            throw new IllegalArgumentException(
                    "Required days must be positive");
        }

        return longestStreak >= requiredDays;
    }
}
