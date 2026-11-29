package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.JPasswordField;
import javax.swing.JOptionPane;

import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;

import interface_adapter.logged_in.ChangePasswordController;
import interface_adapter.logged_in.LoggedInState;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.logged_in.LoggedInViewModelListener;

public class LoggedInView extends JPanel
        implements PropertyChangeListener,
        LoggedInViewModelListener {

    public static final String VIEW_NAME = "logged in";

    private final LoginViewModel loginViewModel;
    private final LoggedInViewModel loggedInViewModel;

    private final JLabel welcomeLabel =
            new JLabel("", SwingConstants.CENTER);

    private final JPasswordField passwordField =
            new JPasswordField(15);

    public LoggedInView(
            LoginViewModel loginViewModel,
            LogoutController logoutController,
            LoggedInViewModel loggedInViewModel,
            ChangePasswordController changePasswordController) {

        this.loginViewModel = loginViewModel;
        this.loggedInViewModel = loggedInViewModel;

        setLayout(new BorderLayout());

        // Display the current username
        add(welcomeLabel, BorderLayout.CENTER);

        // Change password
        JButton changePasswordButton =
                new JButton("Change Password");

        changePasswordButton.addActionListener(e -> {

            if (!loginViewModel.getState().isLoggedIn()) {
                return;
            }

            String password =
                    new String(passwordField.getPassword());

            String username =
                    loginViewModel.getState().getUsername();

            changePasswordController.execute(password, username);
        });

        JPanel passwordPanel = new JPanel(new FlowLayout());

        passwordPanel.add(new JLabel("New Password:"));
        passwordPanel.add(passwordField);

        add(passwordPanel, BorderLayout.NORTH);

        // Create logout button
        JButton logoutButton = new JButton("Log Out");

        logoutButton.addActionListener(e ->
                logoutController.execute());

        JPanel buttonPanel = new JPanel(new FlowLayout());

        buttonPanel.add(changePasswordButton);
        buttonPanel.add(logoutButton);

        add(buttonPanel, BorderLayout.SOUTH);

        loginViewModel.addPropertyChangeListener(this);
        loggedInViewModel.addListener(this);

        updateView();
    }

    private void updateView() {

        LoginState state = loginViewModel.getState();

        LoggedInState loggedInState = new LoggedInState();

        if (state.isLoggedIn()) {
            loggedInState.setUsername(state.getUsername());
        }

        loggedInViewModel.setState(loggedInState);
        loggedInViewModel.notifyStateChanged();
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {

        if ("state".equals(event.getPropertyName())) {
            updateView();
        }
    }

    @Override
    public void stateChanged() {

        LoggedInState state = loggedInViewModel.getState();

        passwordField.setText("");

        if (loginViewModel.getState().isLoggedIn()) {
            welcomeLabel.setText(
                    "Welcome, " + state.getUsername() + "!");
        }
        else {
            welcomeLabel.setText("");
        }
    }

    @Override
    public void passwordChanged() {

        LoggedInState state = loggedInViewModel.getState();

        if (state.getPasswordError() == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Password changed successfully!");

            passwordField.setText("");
        }
        else {
            JOptionPane.showMessageDialog(
                    this,
                    state.getPasswordError());
        }
    }

    public String getViewName() {
        return VIEW_NAME;
    }
}