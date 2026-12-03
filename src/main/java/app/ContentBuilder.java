package app;

import api.WeatherData;
import interface_adapter.delete_study_goal.DeleteStudyGoalController;
import interface_adapter.delete_study_goal.DeleteStudyGoalPresenter;
import interface_adapter.set_study_goal.SetStudyGoalController;
import interface_adapter.set_study_goal.SetStudyGoalPresenter;
import interface_adapter.set_study_goal.SetStudyGoalViewModel;
import interface_adapter.view_study_history.ViewStudyHistoryController;
import interface_adapter.view_study_history.ViewStudyHistoryPresenter;
import interface_adapter.view_study_history.ViewStudyHistoryViewModel;
import interface_adapter.weather_environment.WeatherController;
import interface_adapter.weather_environment.WeatherPresenter;
import interface_adapter.weather_environment.WeatherViewModel;
import javafx.embed.swing.SwingNode;
import javafx.scene.Node;
import use_case.delete_study_goal.DeleteStudyGoalInteractor;
import use_case.set_study_goal.SetStudyGoalInteractor;
import use_case.set_study_goal.SetStudyGoalOutputBoundary;
import use_case.view_study_history.*;
import use_case.weather_environment.WeatherDataInterface;
import use_case.weather_environment.WeatherInputBoundary;
import use_case.weather_environment.WeatherInteractor;
import use_case.weather_environment.WeatherOutputBoundary;
import view.*;

import data_access.SupabaseStudyDataAccessObject;


import interface_adapter.study_streak.StudyStreakController;
import interface_adapter.study_streak.StudyStreakPresenter;
import interface_adapter.study_streak.StudyStreakViewModel;

import use_case.study_streak.StudyStreakCalculator;
import use_case.study_streak.StudyStreakInteractor;

import interface_adapter.study_goal_progress.StudyGoalProgressController;
import interface_adapter.study_goal_progress.StudyGoalProgressPresenter;
import interface_adapter.study_goal_progress.StudyGoalProgressViewModel;

import use_case.study_goal_progress.StudyGoalMinutesCalculator;
import use_case.study_goal_progress.StudyGoalProgressInteractor;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;

import interface_adapter.focus_session.FocusSessionController;
import interface_adapter.focus_session.FocusSessionPresenter;
import interface_adapter.focus_session.FocusSessionViewModel;
import use_case.focus_session.FocusSessionInteractor;
import use_case.focus_session.FocusSessionDataAccessInterface;

import java.util.HashMap;
import java.util.Map;

public class ContentBuilder {
    private final SupabaseStudyDataAccessObject studyGoalDao;
    private final StudySessionDataAccessInterface studySessionDao;


    private final ContentPane content;
    private final ArrayList<NavItem> navItems = new ArrayList<>();
    private final Map<String, Integer> focusSessionTimes = new HashMap<>();


    public ContentBuilder(
            ContentPane content,
            SupabaseStudyDataAccessObject studyGoalDao,
            StudySessionDataAccessInterface sessionDao) {
        this.content = content;
        this.studyGoalDao = studyGoalDao;
        this.studySessionDao = sessionDao;
    }

    public ArrayList<NavItem> getNavItems() {
        return navItems;
    }

    private void register(String label, String viewName, Node node) {
        content.addView(viewName, node);
        navItems.add(new NavItem(label, viewName));
    }

    private Node wrapSwing(JComponent view) {
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> node.setContent(view));
        return node;
    }

    public ContentBuilder addStudyGoalView() {
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> node.setContent(buildStudyGoalView()));
        StackPane.setAlignment(node, Pos.TOP_LEFT);
        register("Study Goal", SetStudyGoalViewModel.VIEW_NAME, node);
        return this;
    }

    private SetStudyGoalView buildStudyGoalView() {
        SetStudyGoalViewModel studyGoalViewModel = new SetStudyGoalViewModel();
        SetStudyGoalOutputBoundary presenter = new SetStudyGoalPresenter(studyGoalViewModel);
        SetStudyGoalInteractor interactor =
                new SetStudyGoalInteractor(
                        studyGoalDao,
                        presenter);
        SetStudyGoalController controller = new SetStudyGoalController(interactor);

        // Delete Study Goal components.
        DeleteStudyGoalPresenter deletePresenter = new DeleteStudyGoalPresenter(studyGoalViewModel);
        DeleteStudyGoalInteractor deleteInteractor =
                new DeleteStudyGoalInteractor(
                        studyGoalDao,
                        deletePresenter);
        DeleteStudyGoalController deleteController = new DeleteStudyGoalController(deleteInteractor);

        SetStudyGoalView view = new SetStudyGoalView(controller, deleteController, studyGoalViewModel, true);

        // Study Goal Progress components.
        StudyGoalProgressViewModel progressViewModel =
                new StudyGoalProgressViewModel();

        StudyGoalProgressPresenter progressPresenter =
                new StudyGoalProgressPresenter(progressViewModel);

        StudyGoalMinutesCalculator minutesCalculator =
                new StudyGoalMinutesCalculator(studySessionDao);

        StudyGoalProgressInteractor progressInteractor =
                new StudyGoalProgressInteractor(
                        studyGoalDao,
                        minutesCalculator,
                        progressPresenter);

        StudyGoalProgressController progressController =
                new StudyGoalProgressController(progressInteractor);

// Connect progress components to the existing Swing view.
        view.bindProgressViewModel(progressViewModel);
        view.bindProgressController(progressController);

        // Study Streak components.
        StudyStreakViewModel streakViewModel =
                new StudyStreakViewModel();

        StudyStreakPresenter streakPresenter =
                new StudyStreakPresenter(streakViewModel);

        StudyStreakCalculator streakCalculator =
                new StudyStreakCalculator();


        StudyStreakInteractor streakInteractor =
                new StudyStreakInteractor(
                        studyGoalDao,
                        studyGoalDao,
                        minutesCalculator,
                        streakCalculator,
                        streakPresenter,
                        studyGoalDao,
                        studyGoalDao,
                        false);

        StudyStreakController streakController =
                new StudyStreakController(streakInteractor);

        // Connect streak components to the existing Swing view.
        view.bindStreakViewModel(streakViewModel);
        view.bindStreakController(streakController);

        return view;
    }

    public ContentBuilder addStudyHistoryView() {
        ViewStudyHistoryViewModel studyHistoryViewModel = new ViewStudyHistoryViewModel();
        ViewStudyHistoryOutputBoundary presenter = new ViewStudyHistoryPresenter(studyHistoryViewModel);
        ViewStudyHistoryInputBoundary interactor = new ViewStudyHistoryInteractor(studySessionDao, presenter);
        ViewStudyHistoryController controller = new ViewStudyHistoryController(interactor);

        ViewStudyHistoryPanel view = new ViewStudyHistoryPanel(studyHistoryViewModel, controller);

        register("Study History", studyHistoryViewModel.VIEW_NAME, wrapSwing(view));
        return this;
    }

    public ContentBuilder addFocusSessionView() {

        FocusSessionViewModel viewModel =
                new FocusSessionViewModel();

        FocusSessionPresenter presenter =
                new FocusSessionPresenter(viewModel);

        FocusSessionDataAccessInterface dataAccess =
                (sessionId, elapsedSeconds) ->
                        focusSessionTimes.put(sessionId, elapsedSeconds);

        FocusSessionInteractor interactor =
                new FocusSessionInteractor(presenter, dataAccess);

        FocusSessionController controller =
                new FocusSessionController(interactor);

        FocusSessionView view = new FocusSessionView();

        view.setFocusSessionController(controller);
        view.setFocusSessionViewModel(viewModel);

        FocusWeatherView combined = new FocusWeatherView(view, buildWeatherView());

        register("Focus Session", "focus session", combined);

        return this;
    }

    public WeatherView buildWeatherView() {
        WeatherViewModel weatherViewModel = new WeatherViewModel();
        WeatherDataInterface weatherData = new WeatherData();

        WeatherOutputBoundary weatherPresenter = new WeatherPresenter(weatherViewModel);
        WeatherInputBoundary weatherInteractor = new WeatherInteractor(weatherData, weatherPresenter);
        WeatherController weatherController = new WeatherController(weatherInteractor);

        WeatherView weatherView = new WeatherView(weatherViewModel);
        weatherView.setWeatherController(weatherController);

        return weatherView;
    }
}
