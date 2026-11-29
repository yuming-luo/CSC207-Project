
package view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class FocusSessionView extends VBox {

    private final Label timerLabel;
    private final Button startButton;
    private final Button pauseButton;
    private final Button endButton;
    private final Button resumeButton;

    public FocusSessionView() {
        setSpacing(20);
        setAlignment(Pos.CENTER);

        Label title = new Label("Focus Session");
        timerLabel = new Label("25:00");

        startButton = new Button("Start");
        pauseButton = new Button("Pause");
        endButton = new Button("End");
        resumeButton = new Button("Resume")

        HBox buttons = new HBox(
                10, startButton, pauseButton, resumeButton, endButton);
        buttons.setAlignment(Pos.CENTER);

        getChildren().addAll(
                title, timerLabel, buttons);
        pauseButton.setDisable(true);
        resumeButton.setDisable(true);
        endButton.setDisable(true);
        // These buttons must be temporarily unclickable until the view model determines when each button should be enabled
    }
}
