package data_access;

import entity.DailyStudyGoalResult;
import entity.GoalType;
import entity.StudyGoal;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PostgresStudyDataAccessObjectTest {
    @Test
    void persistsStudyDataAndScopesOperationsToOwner() throws SQLException {
        String url = System.getenv("STUDY_TEST_JDBC_URL");
        assumeTrue(url != null, "Requires a disposable PostgreSQL database with migration 065 applied");

        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl(url);
        dataSource.setUser(System.getenv("STUDY_TEST_JDBC_USER"));
        dataSource.setPassword(System.getenv("STUDY_TEST_JDBC_PASSWORD"));
        Clock clock = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);
        LocalDate today = LocalDate.now(clock);
        LocalDate yesterday = today.minusDays(1);
        UUID ownerId = createTestAccount(dataSource);
        UUID otherId = createTestAccount(dataSource);
        PostgresStudyDataAccessObject owner = new PostgresStudyDataAccessObject(dataSource, ownerId, clock);
        PostgresStudyDataAccessObject other = new PostgresStudyDataAccessObject(dataSource, otherId, clock);

        owner.recordTargetChange(yesterday, 30);
        owner.save(new StudyGoal(GoalType.DAILY, 40));
        owner.save(new StudyGoal(GoalType.DAILY, 50));
        owner.save(new StudyGoal(GoalType.WEEKLY, 150));
        owner.saveFinalizedResult(new DailyStudyGoalResult(yesterday, 30, 35));
        owner.saveFinalizedResult(new DailyStudyGoalResult(yesterday, 50, 0));
        owner.recordAchievements(Set.of(3, 7));
        owner.recordAchievements(Set.of(3));

        PostgresStudyDataAccessObject reopened = new PostgresStudyDataAccessObject(dataSource, ownerId, clock);
        assertEquals(50, reopened.getGoal(GoalType.DAILY).getTargetMinutes());
        assertEquals(150, reopened.getGoal(GoalType.WEEKLY).getTargetMinutes());
        assertEquals(yesterday, reopened.getFirstRecordedDate());
        assertEquals(50, reopened.getTargetForDate(today));
        assertEquals(1, reopened.getFinalizedResults().size());
        assertEquals(35, reopened.getFinalizedResults().get(0).getCompletedMinutes());
        assertEquals(Set.of(3, 7), reopened.getUnlockedAchievements());

        other.deleteGoal(GoalType.DAILY);
        assertNull(other.getGoal(GoalType.DAILY));
        assertNull(other.getTargetForDate(today));
        assertTrue(other.getFinalizedResults().isEmpty());
        assertTrue(other.getUnlockedAchievements().isEmpty());
        assertNotNull(reopened.getGoal(GoalType.DAILY));

        reopened.deleteGoal(GoalType.DAILY);
        reopened.deleteGoal(GoalType.WEEKLY);
        assertNull(reopened.getGoal(GoalType.DAILY));
        assertNull(reopened.getGoal(GoalType.WEEKLY));
        assertNull(reopened.getTargetForDate(today));
        assertEquals(30, reopened.getTargetForDate(yesterday));
        assertEquals(Set.of(3, 7), reopened.getUnlockedAchievements());
    }

    private UUID createTestAccount(PGSimpleDataSource dataSource) throws SQLException {
        UUID userId = UUID.randomUUID();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO public.\"UserAccount\" (user_id, username) VALUES (?, ?)")) {
            statement.setObject(1, userId);
            statement.setString(2, "study-test-" + userId);
            statement.executeUpdate();
        }
        return userId;
    }
}
