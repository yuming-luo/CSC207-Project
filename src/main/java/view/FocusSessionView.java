
package view;

import entity.FocusSession.FocusSession;
import interface_adapter.focus_session.FocusSessionController;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.ComboBox;
import entity.FocusSession.TimerMode;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
import interface_adapter.focus_session.FocusSessionViewModel;
import interface_adapter.focus_session.FocusSessionViewModel;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeEvent;
import entity.FocusSession.SessionState;
import interface_adapter.focus_session.FocusSessionState;
import javafx.scene.control.TextField;

public class FocusSessionView extends VBox implements PropertyChangeListener{

    private final Label timerLabel;
    private final Label pauseTimerLabel;
    private final Button startButton;
    private final Button pauseButton;
    private final Button endButton;
    private final Button resumeButton;
    private FocusSessionController focusSessionController;
    private final TextField durationSelector;
    private final ComboBox<TimerMode> modeSelector;
    private final ComboBox<String> drinkSelector;
    private final Timeline timeline;
    private FocusSessionViewModel focusSessionViewModel;
    private final DrinkIllustration drinkIllustration = new DrinkIllustration();

    public FocusSessionView() {
        setSpacing(20);
        setAlignment(Pos.CENTER);

        Label title = new Label("Focus Session");
        timerLabel = new Label("25:00");

        startButton = new Button("Start");
        pauseButton = new Button("Pause");
        endButton = new Button("End");
        resumeButton = new Button("Resume");
        // Duration in minutes
        durationSelector = new TextField("25");
        durationSelector.setPromptText("Minutes or mm:ss");
        durationSelector.setPrefColumnCount(9);
        // Timer mode
        modeSelector = new ComboBox<>();
        modeSelector.getItems().addAll(TimerMode.values());
        modeSelector.setValue(TimerMode.COUNT_DOWN);

        // Drink selection
        drinkSelector = new ComboBox<>();
        drinkSelector.getItems().addAll(
                "Matcha", "Coffee", "Tea", "Water");
        drinkSelector.setValue("Matcha");
        timeline = new Timeline(
                new KeyFrame(Duration.seconds(1), event -> {
                    focusSessionController.updateElapsedTime(1);
                    focusSessionController.checkPauseTimeout();
                })
        );

        pauseTimerLabel = new Label("Pause remaining: 15:00");

        pauseTimerLabel.setStyle(
                "-fx-text-fill: #B87575;"
                        + "-fx-font-size: 18px;"
        );

        pauseTimerLabel.setVisible(false);
        pauseTimerLabel.setManaged(false);

        timeline.setCycleCount(Timeline.INDEFINITE);

        getStyleClass().add("focus-session");
        title.getStyleClass().add("focus-title");
        timerLabel.getStyleClass().add("focus-timer");
        startButton.getStyleClass().add("focus-primary");

        HBox buttons = new HBox(
                10, startButton, pauseButton, resumeButton, endButton);
        buttons.setAlignment(Pos.CENTER);

        HBox selectors = new HBox(
                10, durationSelector, modeSelector, drinkSelector
        );
        selectors.setAlignment(Pos.CENTER);

        drinkIllustration.setScaleX(1.4);
        drinkIllustration.setScaleY(1.4);

        javafx.scene.Group enlargedIllustration = new javafx.scene.Group(drinkIllustration);

        getChildren().addAll(
                title, timerLabel, enlargedIllustration, pauseTimerLabel, selectors, buttons);
        pauseButton.setDisable(true);
        resumeButton.setDisable(true);
        endButton.setDisable(true);
        // These buttons must be temporarily unclickable until the view model determines when each button should be enabled
        // Start is not set to disable; when the application first opens, users can only press start
        // The other buttons will become available based on session states

        pauseButton.setOnAction(event -> {
            if (focusSessionController != null) {
                focusSessionController.pause();
            }
        });

        resumeButton.setOnAction(event -> {
            if (focusSessionController != null) {
                focusSessionController.resume();
            }
        });

        endButton.setOnAction(event -> {
            if (focusSessionController != null) {
                focusSessionController.end();
                timeline.stop();
            }
        });
        startButton.setOnAction(event -> {
            if (focusSessionController != null) {
                TimerMode mode = modeSelector.getValue();

                int duration = 0;
                if (mode == TimerMode.COUNT_DOWN) {
                    duration = readCountdownSeconds();
                    if (duration == 0) {
                        timerLabel.setText("Enter minutes or mm:ss");
                        durationSelector.requestFocus();
                        return;
                    }
                }
                focusSessionController.start(
                        duration,
                        mode,
                        drinkSelector.getValue()
                );
                timeline.playFromStart();
            }
        });

        modeSelector.setOnAction(event -> {
            durationSelector.setDisable(modeSelector.getValue() == TimerMode.COUNT_UP);
            updateTimerPreview();
        });

        durationSelector.textProperty().addListener((observable, oldText, newText) -> {
            updateTimerPreview();
        });
        durationSelector.setOnAction(event -> {
            timerLabel.setText(
                    formatTime(readCountdownSeconds())
            );
        });

    }
    public void setFocusSessionController(FocusSessionController focusSessionController) {
        this.focusSessionController = focusSessionController;
    }
    public void setFocusSessionViewModel(
            FocusSessionViewModel focusSessionViewModel) {
        this.focusSessionViewModel = focusSessionViewModel;
        focusSessionViewModel.addPropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        FocusSessionState state = focusSessionViewModel.getState();

        int seconds;

        if (state.getTimerMode() == TimerMode.COUNT_UP) {
            seconds = state.getElapsedSeconds();
        } else {
            seconds = state.getRemainingSeconds();
        }

        timerLabel.setText(formatTime(seconds));
        int totalSeconds = state.getElapsedSeconds() + state.getRemainingSeconds();
        double fill = 1.0;

        if (state.getTimerMode() == TimerMode.COUNT_DOWN && totalSeconds > 0) {
            fill = (double) state.getRemainingSeconds() / totalSeconds;
        }

        drinkIllustration.update(drinkSelector.getValue(), fill);

        updateButtons(state.getSessionState());

        boolean paused = state.getSessionState() == SessionState.PAUSED;

        pauseTimerLabel.setVisible(paused);
        pauseTimerLabel.setManaged(paused);

        if (paused) {
            pauseTimerLabel.setText(
                    "Pause remaining: " +
                            formatTime((int) state.getRemainingPausedSeconds())
            );
        }
    }

    private void updateButtons(SessionState state) {
        boolean running = state == SessionState.RUNNING;
        boolean paused = state == SessionState.PAUSED;

        startButton.setDisable(running || paused);
        pauseButton.setDisable(!running);
        resumeButton.setDisable(!paused);
        endButton.setDisable(!running && !paused);

        durationSelector.setDisable(
                running || paused || modeSelector.getValue() == TimerMode.COUNT_UP
        );
        modeSelector.setDisable(running || paused);
        drinkSelector.setDisable(running || paused);
    }
    private void updateTimerPreview() {
        int seconds = modeSelector.getValue() == TimerMode.COUNT_UP
                ? 0
                : readCountdownSeconds();
        timerLabel.setText(formatTime(seconds));
    }

    private int readCountdownSeconds() {
        String input = durationSelector.getText().trim();
        if (!input.matches("[0-9]+(:[0-5][0-9])?")) {
            return 0;
        }

        String[] parts = input.split(":");
        try {
            int minutes = Integer.parseInt(parts[0]);
            int seconds = parts.length == 2 ? Integer.parseInt(parts[1]) : 0;
            return Math.addExact(Math.multiplyExact(minutes, 60), seconds);
        } catch (NumberFormatException | ArithmeticException exception) {
            return 0;
        }
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;

        return String.format("%02d:%02d", minutes, seconds);
    }
}
