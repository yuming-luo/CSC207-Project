package use_case.change_password;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import data_access.InMemoryUserDataAccessObject;
import entity.UserFactory;

import use_case.session.UserSession;
import java.util.UUID;

public class ChangePasswordInteractorTest {

    @Test
    void testSuccessfulPasswordChange() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();
        userDAO.save(userFactory.create("testuser", "old123"));

        final boolean[] success = {false};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        success[0] = true;
                        assertEquals("testuser", outputData.getUsername());
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        fail("Password change should succeed.");
                    }
                };

        UserSession userSession = new UserSession();

        userSession.setCurrentUserId(
                userDAO.authenticate("testuser", "old123")
        );

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData("new456", "testuser"));

        assertTrue(success[0]);
        assertEquals("new456",
                userDAO.get("testuser").getPassword());
    }

    @Test
    void testEmptyPassword() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();
        userDAO.save(userFactory.create("testuser", "old123"));

        final String[] error = {null};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        fail("Empty password should be rejected.");
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        error[0] = errorMessage;
                    }
                };

        UserSession userSession = new UserSession();

        userSession.setCurrentUserId(
                userDAO.authenticate("testuser", "old123")
        );

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData("", "testuser"));

        assertEquals("New password cannot be empty", error[0]);

        assertEquals("old123",
                userDAO.get("testuser").getPassword());
    }

    @Test
    void testNonexistentUser() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();

        final String[] error = {null};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        fail("Nonexistent user should be rejected.");
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        error[0] = errorMessage;
                    }
                };

        UserSession userSession = new UserSession();
        userSession.setCurrentUserId(UUID.randomUUID());

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData("new456", "unknownuser"));

        assertEquals("User does not exist", error[0]);

        assertFalse(userDAO.existsByName("unknownuser"));
    }

    @Test
    void testSamePassword() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();
        userDAO.save(userFactory.create("testuser", "old123"));

        final String[] error = {null};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        fail("Same password should be rejected.");
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        error[0] = errorMessage;
                    }
                };

        UserSession userSession = new UserSession();

        userSession.setCurrentUserId(
                userDAO.authenticate("testuser", "old123")
        );

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData("old123", "testuser"));

        assertEquals(
                "New password cannot be the same as the old password",
                error[0]);

        assertEquals("old123",
                userDAO.get("testuser").getPassword());
    }

    @Test
    void testNullPassword() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();
        userDAO.save(userFactory.create("testuser", "old123"));

        final String[] error = {null};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        fail("Null password should be rejected.");
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        error[0] = errorMessage;
                    }
                };

        UserSession userSession = new UserSession();

        userSession.setCurrentUserId(
                userDAO.authenticate("testuser", "old123")
        );

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData(null, "testuser"));

        assertEquals("New password cannot be empty", error[0]);

        assertEquals("old123",
                userDAO.get("testuser").getPassword());
    }

    @Test
    void testCannotChangeAnotherUsersPassword() {

        InMemoryUserDataAccessObject userDAO =
                new InMemoryUserDataAccessObject();

        UserFactory userFactory = new UserFactory();

        userDAO.save(userFactory.create("alice", "alice123"));
        userDAO.save(userFactory.create("bob", "bob123"));

        UserSession userSession = new UserSession();

        userSession.setCurrentUserId(
                userDAO.authenticate("alice", "alice123")
        );

        final String[] error = {null};

        ChangePasswordOutputBoundary presenter =
                new ChangePasswordOutputBoundary() {

                    @Override
                    public void prepareSuccessView(
                            ChangePasswordOutputData outputData) {

                        fail("Cannot change another user's password.");
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        error[0] = errorMessage;
                    }
                };

        ChangePasswordInteractor interactor =
                new ChangePasswordInteractor(
                        userDAO, presenter, userSession);

        interactor.execute(
                new ChangePasswordInputData("new123", "bob")
        );

        assertNotNull(error[0]);

        assertEquals(
                "bob123",
                userDAO.get("bob").getPassword()
        );
    }
}

