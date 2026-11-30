package data_access;

import entity.User;
import use_case.login.LoginUserDataAccessInterface;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.change_password.ChangePasswordUserDataAccessInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class SupabaseUserDataAccessObject
        implements LoginUserDataAccessInterface,
        SignupUserDataAccessInterface,
        ChangePasswordUserDataAccessInterface {

    @Override
    public boolean existsByName(String username) {

        String sql = "SELECT 1 FROM public.\"UserAccount\" "
                + "WHERE username = ?";

        try (Connection connection = SupabaseDataBase.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }

        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check user", e);
        }
    }

    @Override
    public void save(User user) {

        String sql = "INSERT INTO public.\"UserAccount\" "
                + "(username, password, created_at) "
                + "VALUES (?, ?, CURRENT_DATE)";

        try (Connection connection = SupabaseDataBase.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getUsername());
            statement.setString(
                    2,
                    PasswordHasher.hash(user.getPassword())
            );

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save user", e);
        }
    }

    @Override
    public UUID authenticate(String username, String password) {

        String sql = "SELECT user_id, password "
                + "FROM public.\"UserAccount\" WHERE username = ?";

        try (Connection connection = SupabaseDataBase.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    String storedPassword = result.getString("password");

                    if (PasswordHasher.matches(password, storedPassword)) {
                        return result.getObject("user_id", UUID.class);
                    }
                }

                return null;
            }

        } catch (SQLException e) {
            throw new IllegalStateException("Authentication failed", e);
        }
    }
    @Override
    public Result changePassword(
            UUID userId,
            String username,
            String newPassword) {

        String selectSql =
                "SELECT password FROM public.\"UserAccount\" "
                        + "WHERE user_id = ? AND username = ?";

        String updateSql =
                "UPDATE public.\"UserAccount\" "
                        + "SET password = ? "
                        + "WHERE user_id = ? AND username = ? "
                        + "AND password IS NOT DISTINCT FROM ?";

        try (Connection connection = SupabaseDataBase.getConnection()) {

            String oldPassword;

            try (PreparedStatement statement =
                         connection.prepareStatement(selectSql)) {

                statement.setObject(1, userId);
                statement.setString(2, username);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        return Result.USER_NOT_FOUND;
                    }

                    oldPassword = result.getString("password");
                }
            }

            if (PasswordHasher.matches(newPassword, oldPassword)) {
                return Result.SAME_PASSWORD;
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(updateSql)) {

                statement.setString(
                        1, PasswordHasher.hash(newPassword));
                statement.setObject(2, userId);
                statement.setString(3, username);
                statement.setString(4, oldPassword);

                if (statement.executeUpdate() != 1) {
                    throw new IllegalStateException(
                            "Password update failed");
                }
            }

            return Result.SUCCESS;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Failed to change password", e);
        }
    }
}
