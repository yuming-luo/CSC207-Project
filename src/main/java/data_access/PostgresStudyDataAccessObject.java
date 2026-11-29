package data_access;

import entity.DailyStudyGoalResult;
import entity.GoalType;
import entity.StudyGoal;
import use_case.delete_study_goal.DeleteStudyGoalDataAccessInterface;
import use_case.set_study_goal.SetStudyGoalDataAccessInterface;
import use_case.study_streak.DailyGoalTargetHistoryDataAccessInterface;
import use_case.study_streak.StudyAchievementDataAccessInterface;
import use_case.study_streak.StudyStreakDataAccessInterface;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** JDBC storage scoped to the owner supplied by the application. */
public final class PostgresStudyDataAccessObject implements SetStudyGoalDataAccessInterface,
        DeleteStudyGoalDataAccessInterface, DailyGoalTargetHistoryDataAccessInterface,
        StudyStreakDataAccessInterface, StudyAchievementDataAccessInterface {

    private static final String UPSERT_HISTORY =
            " ON CONFLICT (user_id, effective_date) DO UPDATE"
                    + " SET target_minutes = EXCLUDED.target_minutes";

    private final DataSource dataSource;
    private final UUID userId;
    private final Clock clock;

    public PostgresStudyDataAccessObject(UUID userId) {
        this(SupabaseDataBase.getDataSource(), userId, Clock.systemDefaultZone());
    }

    public PostgresStudyDataAccessObject(DataSource dataSource, UUID userId, Clock clock) {
        this.dataSource = Objects.requireNonNull(dataSource);
        this.userId = Objects.requireNonNull(userId);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void save(StudyGoal goal) {
        // The goal and its history change are committed in the same statement.
        String sql = "WITH saved AS (INSERT INTO public.\"StudyGoal\""
                + " (user_id, goal_type, \"targetMinutes\", created_at, updated_at)"
                + " SELECT ?, CAST(? AS public.goaltype), ?, dates.day, dates.day"
                + " FROM (VALUES (CAST(? AS date))) AS dates(day) WHERE true"
                + " ON CONFLICT (user_id, goal_type) DO UPDATE"
                + " SET \"targetMinutes\" = EXCLUDED.\"targetMinutes\", updated_at = EXCLUDED.updated_at"
                + " RETURNING user_id, goal_type, \"targetMinutes\", updated_at)"
                + " INSERT INTO public.study_daily_target_history"
                + " (user_id, effective_date, target_minutes)"
                + " SELECT user_id, updated_at, \"targetMinutes\" FROM saved WHERE goal_type = 'DAILY'"
                + UPSERT_HISTORY;
        execute(sql, goal.getGoalType().name(), goal.getTargetMinutes(), LocalDate.now(clock));
    }

    @Override
    public StudyGoal getGoal(GoalType goalType) {
        return query("SELECT \"targetMinutes\" FROM public.\"StudyGoal\" WHERE user_id = ? AND goal_type = CAST(? AS public.goaltype)",
                rows -> rows.next() ? new StudyGoal(goalType, Math.toIntExact(rows.getLong(1))) : null,
                goalType.name());
    }

    @Override
    public void deleteGoal(GoalType goalType) {
        String sql = "WITH removed AS (DELETE FROM public.\"StudyGoal\""
                + " WHERE user_id = ? AND goal_type = CAST(? AS public.goaltype) RETURNING user_id, goal_type)"
                + " INSERT INTO public.study_daily_target_history"
                + " (user_id, effective_date, target_minutes)"
                + " SELECT user_id, ?, NULL FROM removed WHERE goal_type = 'DAILY'"
                + UPSERT_HISTORY;
        execute(sql, goalType.name(), LocalDate.now(clock));
    }

    @Override
    public void recordTargetChange(LocalDate effectiveDate, Integer targetMinutes) {
        execute("INSERT INTO public.study_daily_target_history"
                        + " (user_id, effective_date, target_minutes) VALUES (?, ?, ?)" + UPSERT_HISTORY,
                Objects.requireNonNull(effectiveDate), targetMinutes);
    }

    @Override
    public Integer getTargetForDate(LocalDate date) {
        return query("SELECT target_minutes FROM public.study_daily_target_history"
                        + " WHERE user_id = ? AND effective_date <= ? ORDER BY effective_date DESC LIMIT 1",
                rows -> rows.next() ? rows.getObject(1, Integer.class) : null, Objects.requireNonNull(date));
    }

    @Override
    public LocalDate getFirstRecordedDate() {
        return query("SELECT min(effective_date) FROM public.study_daily_target_history WHERE user_id = ?",
                rows -> rows.next() ? rows.getObject(1, LocalDate.class) : null);
    }

    @Override
    public void saveFinalizedResult(DailyStudyGoalResult result) {
        execute("INSERT INTO public.study_daily_results"
                        + " (user_id, study_date, target_minutes, completed_minutes) VALUES (?, ?, ?, ?)"
                        + " ON CONFLICT (user_id, study_date) DO NOTHING",
                result.getDate(), result.getTargetMinutes(), result.getCompletedMinutes());
    }

    @Override
    public List<DailyStudyGoalResult> getFinalizedResults() {
        return query("SELECT study_date, target_minutes, completed_minutes FROM public.study_daily_results"
                + " WHERE user_id = ? ORDER BY study_date", rows -> {
                    List<DailyStudyGoalResult> results = new ArrayList<>();
                    while (rows.next()) {
                        results.add(new DailyStudyGoalResult(rows.getObject(1, LocalDate.class),
                                rows.getInt(2), rows.getInt(3)));
                    }
                    return results;
                });
    }

    @Override
    public void recordAchievements(Set<Integer> milestones) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO public.study_achievements (user_id, milestone_days) VALUES (?, ?)"
                             + " ON CONFLICT (user_id, milestone_days) DO NOTHING")) {
            connection.setAutoCommit(false);
            try {
                statement.setObject(1, userId);
                for (int milestone : milestones) {
                    statement.setInt(2, milestone);
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            }
            catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                }
                catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
        catch (SQLException exception) {
            throw storageFailure(exception);
        }
    }

    @Override
    public Set<Integer> getUnlockedAchievements() {
        return query("SELECT milestone_days FROM public.study_achievements WHERE user_id = ?", rows -> {
            Set<Integer> milestones = new HashSet<>();
            while (rows.next()) {
                milestones.add(rows.getInt(1));
            }
            return milestones;
        });
    }

    private void execute(String sql, Object... arguments) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = prepare(connection, sql, arguments)) {
            statement.executeUpdate();
        }
        catch (SQLException exception) {
            throw storageFailure(exception);
        }
    }

    private <T> T query(String sql, ResultReader<T> reader, Object... arguments) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = prepare(connection, sql, arguments);
             ResultSet rows = statement.executeQuery()) {
            return reader.read(rows);
        }
        catch (SQLException exception) {
            throw storageFailure(exception);
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, Object[] arguments)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            statement.setObject(1, userId);
            for (int index = 0; index < arguments.length; index++) {
                if (arguments[index] == null) {
                    statement.setNull(index + 2, Types.INTEGER);
                }
                else {
                    statement.setObject(index + 2, arguments[index]);
                }
            }
            return statement;
        }
        catch (SQLException exception) {
            try {
                statement.close();
            }
            catch (SQLException closeFailure) {
                exception.addSuppressed(closeFailure);
            }
            throw exception;
        }
    }

    private IllegalStateException storageFailure(SQLException exception) {
        return new IllegalStateException("Could not access saved study data.", exception);
    }

    private interface ResultReader<T> {
        T read(ResultSet rows) throws SQLException;
    }
}
