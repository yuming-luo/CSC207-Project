package view;

import entity.GoalType;
import interface_adapter.set_study_goal.SetStudyGoalController;
import interface_adapter.set_study_goal.SetStudyGoalState;
import interface_adapter.set_study_goal.SetStudyGoalViewModel;
import interface_adapter.delete_study_goal.DeleteStudyGoalController;

import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import javax.swing.BoxLayout;
import javax.swing.JProgressBar;

import interface_adapter.study_goal_progress.StudyGoalProgressState;
import interface_adapter.study_goal_progress.StudyGoalProgressViewModel;
import javax.swing.SwingUtilities;

import interface_adapter.study_goal_progress.StudyGoalProgressController;
import java.time.LocalDate;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;

/**
 * View for setting daily or weekly study goals.
 */
public class SetStudyGoalView extends JPanel
        implements PropertyChangeListener {

    private final SetStudyGoalController controller;
    private final SetStudyGoalViewModel viewModel;
    private final DeleteStudyGoalController deleteController;

    private final JComboBox<GoalType> goalTypeBox =
            new JComboBox<>(GoalType.values());

    private final JTextField minutesField = new JTextField(8);
    private final JLabel messageLabel = new JLabel(" ");

    private final JLabel progressDetailsLabel =
            new JLabel("Study progress not loaded.");

    private final JLabel progressPercentageLabel =
            new JLabel("Not loaded");

    private final JProgressBar progressBar =
            new JProgressBar(0, 100);

    private final JLabel progressMessageLabel =
            new JLabel(" ");

    private StudyGoalProgressController progressController;

    public SetStudyGoalView(SetStudyGoalController controller,
                            DeleteStudyGoalController deleteController,
                            SetStudyGoalViewModel viewModel) {
        this.controller = controller;
        this.deleteController = deleteController;
        this.viewModel = viewModel;


        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

// First row: goal settings and buttons.
        JPanel controlsPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 8));

        controlsPanel.add(new JLabel("Goal type:"));
        controlsPanel.add(goalTypeBox);

        controlsPanel.add(new JLabel("Target minutes:"));
        controlsPanel.add(minutesField);

        JButton saveButton = new JButton("Save Goal");
        controlsPanel.add(saveButton);

        JButton deleteButton = new JButton("Delete Goal");
        controlsPanel.add(deleteButton);

        controlsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        controlsPanel.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                controlsPanel.getPreferredSize().height));

        add(controlsPanel);

        // Second row: Save/Delete result message.
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(messageLabel);


        JPanel progressPanel = new JPanel();
        progressPanel.setLayout(
                new BoxLayout(progressPanel, BoxLayout.Y_AXIS));

        progressPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        progressPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 0, 0, 0));

        progressBar.setPreferredSize(new Dimension(300, 24));
        progressBar.setMaximumSize(new Dimension(300, 24));
        progressBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        progressBar.setStringPainted(false);

        progressPanel.add(new JLabel("Study Goal Progress"));
        progressPanel.add(progressDetailsLabel);
        progressPanel.add(progressPercentageLabel);
        progressPanel.add(progressBar);
        progressPanel.add(progressMessageLabel);

        add(progressPanel);

        saveButton.addActionListener(event -> {
            try {
                int minutes = Integer.parseInt(
                        minutesField.getText().trim());

                GoalType goalType =
                        (GoalType) goalTypeBox.getSelectedItem();

                controller.execute(goalType, minutes);
            }
            catch (NumberFormatException error) {
                messageLabel.setText("Please enter numbers.");
            }
        });

        deleteButton.addActionListener(event -> {
            GoalType goalType =
                    (GoalType) goalTypeBox.getSelectedItem();

            deleteController.execute(goalType);
        });

        viewModel.addPropertyChangeListener(this);
    }


    @Override
    public void propertyChange(PropertyChangeEvent event) {
        SetStudyGoalState state = viewModel.getState();

        if (!state.getError().isEmpty()) {
            messageLabel.setText(state.getError());
        }
        else {
            messageLabel.setText(state.getMessage());

            // Refresh progress after a successful save or delete.
            refreshProgress();
        }
    }

    /**
     * Updates the progress section using the latest progress state.
     *
     * @param state the progress information to display
     */
    private void updateProgressDisplay(StudyGoalProgressState state) {
        if (state == null) {
            progressDetailsLabel.setText("Study progress not loaded.");
            progressBar.setValue(0);
            progressPercentageLabel.setText("Not loaded");
            progressMessageLabel.setText(" ");
            return;
        }

        if (!state.isGoalExists()) {
            minutesField.setText("");
            progressDetailsLabel.setText("No goal set.");
            progressBar.setValue(0);
            progressPercentageLabel.setText("0.0%");
            progressMessageLabel.setText(state.getMessage());
            return;
        }
        minutesField.setText(
                String.valueOf(state.getTargetMinutes()));

        progressDetailsLabel.setText(
                state.getCompletedMinutes() + " / "
                        + state.getTargetMinutes() + " minutes studied");


        // Cap the displayed percentage between 0% and 100%.
        double displayPercentage = Math.min(100.0,
                Math.max(0.0, state.getProgressPercentage()));

        progressBar.setValue((int) Math.round(displayPercentage));

        progressPercentageLabel.setText(
                String.format("%.1f%%", displayPercentage));

        // Update the status message too.
        progressMessageLabel.setText(state.getMessage());
    }

    /**
     * Connects the progress view model to this Swing view.
     *
     * @param progressViewModel the progress view model
     */
    public void bindProgressViewModel(
            StudyGoalProgressViewModel progressViewModel) {

        if (progressViewModel == null) {
            throw new IllegalArgumentException(
                    "Progress view model cannot be null");
        }

        progressViewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                StudyGoalProgressState state =
                        progressViewModel.getState();

                SwingUtilities.invokeLater(
                        () -> updateProgressDisplay(state));
            }
        });

        // Display any progress information already available.
        SwingUtilities.invokeLater(
                () -> updateProgressDisplay(progressViewModel.getState()));
    }

    /**
     * Connects the progress controller to this view.
     *
     * @param progressController the controller for retrieving progress
     */
    public void bindProgressController(
            StudyGoalProgressController progressController) {

        if (progressController == null) {
            throw new IllegalArgumentException(
                    "Progress controller cannot be null");
        }

        this.progressController = progressController;

        // Refresh when the user switches between DAILY and WEEKLY.

        goalTypeBox.addActionListener(event -> {
            // Clear messages from the previously selected goal.
            messageLabel.setText(" ");

            // Load progress for the newly selected goal.
            refreshProgress();
        });

        // Load progress for the initially selected goal.
        refreshProgress();
    }

    /**
     * Requests the latest progress for the selected goal.
     */
    private void refreshProgress() {
        if (progressController == null) {
            return;
        }

        GoalType selectedGoalType =
                (GoalType) goalTypeBox.getSelectedItem();

        if (selectedGoalType != null) {
            progressController.execute(
                    selectedGoalType,
                    LocalDate.now());
        }
    }
}
