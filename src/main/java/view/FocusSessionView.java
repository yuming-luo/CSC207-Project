
package view;

import entity.FocusSession.FocusSession;
import interface_adapter.focus_session.FocusSessionController;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.ComboBox;
import entity.FocusSession.TimerMode;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;

public class FocusSessionView extends VBox {

    private final Label timerLabel;
    private final Button startButton;
    private final Button pauseButton;
    private final Button endButton;
    private final Button resumeButton;
    private FocusSessionController focusSessionController;
    private final ComboBox<Integer> durationSelector;
    private final ComboBox<TimerMode> modeSelector;
    private final ComboBox<String> drinkSelector;
    private final Timeline timeline;
    private FocusSessionViewModel focusSessionViewModel;

    public FocusSessionView() {
        setSpacing(20);
        setAlignment(Pos.CENTER);

        Label title = new Label("Focus Session");
        timerLabel = new Label("25:00");
        // Style timer
        timerLabel.setStyle(
                "-fx-background-color: #98AA86;"
                        + "-fx-text-fill: #F9DCE4;"
                        + "-fx-font-size: 48px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 12;"
                        + "-fx-padding: 10 35 10 35;"
        );

        startButton = new Button("Start");
        pauseButton = new Button("Pause");
        endButton = new Button("End");
        resumeButton = new Button("Resume");
        // Duration in minutes
        durationSelector = new ComboBox<>();
        durationSelector.getItems().addAll(15, 25, 30, 45, 60);
        durationSelector.setValue(25);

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
                })
        );

        timeline.setCycleCount(Timeline.INDEFINITE);

        HBox buttons = new HBox(
                10, startButton, pauseButton, resumeButton, endButton);
        buttons.setAlignment(Pos.CENTER);

        HBox selectors = new HBox(
                10, durationSelector, modeSelector, drinkSelector
        );
        selectors.setAlignment(Pos.CENTER);

        getChildren().addAll(
                title, timerLabel, selectors, buttons);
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

        endButton.setOnAction(event -> {
            if (focusSessionController != null) {
                focusSessionController.end();
                timeline.stop();
            }
        });
        startButton.setOnAction(event -> {
            if (focusSessionController != null) {
                TimerMode mode = modeSelector.getValue();

                int duration = mode == TimerMode.COUNT_UP
                        ? 0
                        : durationSelector.getValue() * 60;

                focusSessionController.start(
                        duration,
                        mode,
                        drinkSelector.getValue()
                );
            }
            timeline.playFromStart();
        });
        modeSelector.setOnAction(event -> {
            durationSelector.setDisable(
                    modeSelector.getValue() == TimerMode.COUNT_UP
            );
        });
    }
    public void setFocusSessionController(FocusSessionController focusSessionController) {
        this.focusSessionController = focusSessionController;
    }
}
