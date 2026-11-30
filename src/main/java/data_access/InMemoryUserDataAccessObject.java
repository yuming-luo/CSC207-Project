package data_access;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import entity.User;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.login.LoginUserDataAccessInterface;
import use_case.change_password.ChangePasswordUserDataAccessInterface;

public class InMemoryUserDataAccessObject
        implements SignupUserDataAccessInterface,
                    LoginUserDataAccessInterface,
                    ChangePasswordUserDataAccessInterface {

    private final Map<String, User> users = new HashMap<>();
    private final Map<String, UUID> userIds = new HashMap<>();

    @Override
    public boolean existsByName(String username) {
        return users.containsKey(username);
    }

    @Override
    public void save(User user) {
        users.put(user.getUsername(), user);
        userIds.computeIfAbsent(
                user.getUsername(),
                username -> UUID.randomUUID()
        );
    }
    public User get(String username) {
        return users.get(username);
    }

    @Override
    public Result changePassword(
            UUID userId,
            String username,
            String newPassword) {

        User user = users.get(username);

        if (userId == null || user == null
                || !userId.equals(userIds.get(username))) {
            return Result.USER_NOT_FOUND;
        }

        if (user.getPassword().equals(newPassword)) {
            return Result.SAME_PASSWORD;
        }

        users.put(username, new User(username, newPassword));

        return Result.SUCCESS;
    }

    @Override
    public UUID authenticate(String username, String password) {
        User user = users.get(username);

        if (user == null || !user.getPassword().equals(password)) {
            return null;
        }

        return userIds.get(username);
    }
}