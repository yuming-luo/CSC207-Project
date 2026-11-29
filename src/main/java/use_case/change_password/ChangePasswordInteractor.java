package use_case.change_password;

import entity.User;
import entity.UserFactory;

public class ChangePasswordInteractor
        implements ChangePasswordInputBoundary {

    private final ChangePasswordUserDataAccessInterface userDataAccessObject;
    private final ChangePasswordOutputBoundary userPresenter;
    private final UserFactory userFactory;

    public ChangePasswordInteractor(
            ChangePasswordUserDataAccessInterface userDataAccessObject,
            ChangePasswordOutputBoundary userPresenter,
            UserFactory userFactory) {

        this.userDataAccessObject = userDataAccessObject;
        this.userPresenter = userPresenter;
        this.userFactory = userFactory;
    }

    @Override
    public void execute(ChangePasswordInputData inputData) {

        if (inputData.getPassword() == null
                || inputData.getPassword().isEmpty()) {
            userPresenter.prepareFailView(
                    "New password cannot be empty");
        }
        else if (!userDataAccessObject.existsByName(
                inputData.getUsername())) {
            userPresenter.prepareFailView("User does not exist");
        }
        else if (userDataAccessObject.get(inputData.getUsername())
                .getPassword().equals(inputData.getPassword())) {
            userPresenter.prepareFailView(
                    "New password cannot be the same as the old password");
        }
        else {
            final User user = userFactory.create(
                    inputData.getUsername(),
                    inputData.getPassword());

            userDataAccessObject.changePassword(user);

            final ChangePasswordOutputData outputData =
                    new ChangePasswordOutputData(user.getUsername());

            userPresenter.prepareSuccessView(outputData);
        }
    }
}