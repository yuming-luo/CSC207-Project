package use_case.study_goal_progress;

import entity.GoalType;

/**
 * Output data for displaying study goal progress.
 */
public class StudyGoalProgressOutputData {

    private final GoalType goalType;
    private final boolean goalExists;
    private final int targetMinutes;
    private final int completedMinutes;
    private final double progressPercentage;
    private final boolean goalMet;

    public StudyGoalProgressOutputData(
            GoalType goalType,
            boolean goalExists,
            int targetMinutes,
            int completedMinutes,
            double progressPercentage,
            boolean goalMet) {

        this.goalType = goalType;
        this.goalExists = goalExists;
        this.targetMinutes = targetMinutes;
        this.completedMinutes = completedMinutes;
        this.progressPercentage = progressPercentage;
        this.goalMet = goalMet;
    }

    public GoalType getGoalType() {
        return goalType;
    }

    public boolean isGoalExists() {
        return goalExists;
    }

    public int getTargetMinutes() {
        return targetMinutes;
    }

    public int getCompletedMinutes() {
        return completedMinutes;
    }

    public double getProgressPercentage() {
        return progressPercentage;
    }

    public boolean isGoalMet() {
        return goalMet;
    }
}