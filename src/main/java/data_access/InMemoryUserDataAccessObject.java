package data_access;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

import entity.User;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.login.LoginUserDataAccessInterface;
import use_case.change_password.ChangePasswordUserDataAccessInterface;

public class InMemoryUserDataAccessObject
        implements SignupUserDataAccessInterface,
                    LoginUserDataAccessInterface,
                    ChangePasswordUserDataAccessInterface {

    private final Map<String, User> users = new HashMap<>();

    @Override
    public boolean existsByName(String username) {
        return users.containsKey(username);
    }

    @Override
    public void save(User user) {
        users.put(user.getUsername(), user);
    }

    /** Snapshot of registered usernames for the local Friends directory. */
    public List<String> getUsernames() {
        return List.copyOf(users.keySet());
    }

    @Override
    public User get(String username) {
        return users.get(username);
    }
    @Override
    public void changePassword(User user) {
        users.put(user.getUsername(), user);
    }
}