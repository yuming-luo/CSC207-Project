package use_case.change_password;

import java.util.UUID;

public interface ChangePasswordUserDataAccessInterface {

    enum Result {
        SUCCESS,
        SAME_PASSWORD,
        USER_NOT_FOUND
    }

    Result changePassword(
            UUID userId,
            String username,
            String newPassword);
}