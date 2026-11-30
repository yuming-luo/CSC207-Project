package use_case.session;

import java.util.UUID;

public class UserSession implements CurrentUser {

    private UUID currentUserId;

    public void setCurrentUserId(UUID userId) {
        this.currentUserId = userId;
    }

    @Override
    public UUID getCurrentUserId() {
        return currentUserId;
    }

    @Override
    public boolean isLoggedIn() {
        return currentUserId != null;
    }

    public void clear() {
        currentUserId = null;
    }
}