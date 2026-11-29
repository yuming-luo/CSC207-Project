package view;

import java.io.File;

import entity.Weather;
import interface_adapter.weather_environment.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.*;

public class WeatherView extends StackPane implements WeatherViewModelListener{
    private final WeatherViewModel weatherViewModel;

    private final TextField cityInputField = new TextField();
    private final Label cityErrorField = new Label();
    private final Button select = new Button("Select");
    private final Region background = new Region();

    private WeatherController weatherController = null;

    private String weatherImage = "default.jpg";

    public WeatherView(WeatherViewModel weatherViewModel) {
        this.weatherViewModel = weatherViewModel;
        this.weatherViewModel.addListener(this);

        this.setPrefSize(400, 400);
        setBackgroundImage(weatherImage);

        // Foreground components
        final Label title = new Label("Set Weather");

        cityInputField.setPrefColumnCount(15);
        cityInputField.setPromptText("City");

        final HBox cityRow = new HBox(8, new Label("City"), cityInputField);
        cityRow.setAlignment(Pos.CENTER_RIGHT);

        cityErrorField.setStyle("-fx-text-fill: #ff6b6b;");

        final VBox controls = new VBox(8, title, cityRow, cityErrorField, select);
        controls.setAlignment(Pos.BOTTOM_RIGHT);
        controls.setPadding(new Insets(12));
        controls.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        controls.setStyle("-fx-background-color: rgba(255,255,255,0.6); -fx-background-radius: 12;");

        StackPane.setAlignment(controls, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(controls, new Insets(16));

        cityInputField.textProperty().addListener((obs, oldText, newText) -> {
            final WeatherState currentState = weatherViewModel.getState();
            currentState.setCity(newText);
            weatherViewModel.setState(currentState);
        });

        // Execute Controller on button click and set background
        select.setOnAction( evt -> {
                        if (evt.getSource().equals(select)) {
                            final WeatherState currentState = weatherViewModel.getState();

                            weatherController.execute(currentState.getCity());
                            Weather weather = currentState.getWeather();
                            if (weather != null) {
                                weatherImage = weather.getImage();
                                System.out.println(weatherImage);
                                setBackgroundImage(weatherImage);
                            }
                        }
                }
        );

        getChildren().addAll(background, controls);

    }

    private void setBackgroundImage(String imageName) {
        final Image image = new Image(new File("images/" + imageName).toURI().toString());
        final BackgroundSize cover = new BackgroundSize(100, 100, true, true, false, true);
        background.setBackground(new Background(new BackgroundImage(
                image, BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER, cover)));
    }

    @Override
    public void stateChanged() {
        Platform.runLater(() -> {
            setFields(weatherViewModel.getState());
            cityErrorField.setText(weatherViewModel.getState().getWeatherError());
        });
    }

    private void setFields(WeatherState state) {
        cityInputField.setText(state.getCity());
    }

    public void setWeatherController(WeatherController weatherController) {
        this.weatherController = weatherController;
    }
}
