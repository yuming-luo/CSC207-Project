package use_case.logout;

import use_case.session.UserSession;

public class LogoutInteractor implements LogoutInputBoundary {

    private final LogoutOutputBoundary logoutPresenter;
    private final UserSession userSession;

    public LogoutInteractor(
            LogoutOutputBoundary logoutPresenter,
            UserSession userSession) {

        this.logoutPresenter = logoutPresenter;
        this.userSession = userSession;
    }

    @Override
    public void execute() {
        userSession.clear();
        logoutPresenter.prepareSuccessView();
    }
}